#!/usr/bin/env python3
"""Prepare the pinned Mojo Android runtime as Prism's build-time foundation."""
from pathlib import Path
import re
import sys


def replace_once(path: Path, old: str, new: str) -> None:
    source = path.read_text(encoding="utf-8")
    count = source.count(old)
    if count == 0 and new in source:
        return
    if count != 1:
        raise RuntimeError(f"Expected exactly one occurrence of {old!r} in {path}; found {count}")
    path.write_text(source.replace(old, new, 1), encoding="utf-8")


def prepare(root: Path) -> None:
    root = root.resolve()
    app = root / "app_mojo"
    build = app / "build.gradle"
    manifest = app / "src/main/AndroidManifest.xml"
    tools = app / "src/main/java/git/artdeell/mojo/Tools.java"
    account_spinner = app / "src/main/java/com/kdt/mcgui/AccountSpinner.java"
    main_layouts = (
        app / "src/main/res/layout/activity_mojo_ui.xml",
        app / "src/main/res/layout-land/activity_mojo_ui.xml",
    )
    resources = app / "src/main/res"

    for required in (build, manifest, tools, account_spinner, resources, *main_layouts):
        if not required.exists():
            raise RuntimeError(f"Pinned Mojo checkout is incomplete: {required}")

    # Distinguish Prism from the donor at Android package-manager level.
    replacements = [
        ('applicationId "git.artdeell.mjlaunch"', 'applicationId "org.prism.launcher"'),
        ('minSdkVersion 21', 'minSdkVersion 28'),
        ("resValue 'string', 'group_id', 'git.artdeell'", "resValue 'string', 'group_id', 'org.prism'"),
        ("resValue 'string', 'application_package', 'git.artdeell.mjlaunch.debug'", "resValue 'string', 'application_package', 'org.prism.launcher.debug'"),
        ("resValue 'string', 'storageProviderAuthorities', 'git.artdeell.mjlaunch.scoped.gamefolder.debug'", "resValue 'string', 'storageProviderAuthorities', 'org.prism.launcher.scoped.gamefolder.debug'"),
        ("resValue 'string', 'storageProviderAuthorities', 'git.artdeell.mjlaunch.scoped.gamefolder'", "resValue 'string', 'storageProviderAuthorities', 'org.prism.launcher.scoped.gamefolder'"),
        ("resValue 'string', 'application_package', 'git.artdeell.mjlaunch'", "resValue 'string', 'application_package', 'org.prism.launcher'"),
    ]
    for old, new in replacements:
        replace_once(build, old, new)

    # Keep Mojo's established Application implementation as the platform bootstrap.
    # PrismApplication subclasses it and initializes Prism's core after donor setup.
    replace_once(manifest, 'android:name=".MojoApplication"',
                 'android:name="org.prism.launcher.android.core.PrismApplication"')

    # Android selects layout/ or layout-land/ according to device orientation.
    # Both variants must instantiate Prism's home fragment, or the donor UI
    # reappears whenever the activity uses the other orientation.
    for main_layout in main_layouts:
        replace_once(main_layout,
                     'android:name="git.artdeell.mojo.fragments.MainMenuFragment"',
                     'android:name="org.prism.launcher.android.ui.PrismHomeFragment"')

    replace_once(account_spinner,
                 """        if(account == null) {
            if(i == 0) {
                createAccount();
            }else {
                Tools.showError(adapterView.getContext(), new NullPointerException());
            }
            return;
        }""",
                 """        if (account == null) {
            // Position zero is the explicit "Add account" row. Its adapter view
            // already invokes createAccount() on a real user click. Ignore the
            // selection callback here because setSelection(0) during reload is
            // also reported as onItemSelected() on an empty account list.
            return;
        }""")

    replace_once(tools, 'public static String APP_NAME = "MojoLauncher";',
                 'public static String APP_NAME = "PrismLauncher";')
    source = tools.read_text(encoding="utf-8").replace("PojavLauncher", "PrismLauncher")
    tools.write_text(source, encoding="utf-8")

    changed_names = 0
    for strings_file in resources.glob("values*/strings.xml"):
        content = strings_file.read_text(encoding="utf-8")
        updated, count = re.subn(
            r'(<string\s+name="app_short_name"[^>]*>).*?(</string>)',
            r'\1Prism Launcher\2', content, count=1, flags=re.DOTALL)
        if count:
            strings_file.write_text(updated, encoding="utf-8")
            changed_names += 1
    if changed_names == 0:
        raise RuntimeError("No app_short_name resource found; refusing donor-branded build")

    # A Prism debug build must not pick up donor release signing or private API key files.
    for private_file in (app / "mojo_release_next.jks", app / "mojo_upload_next.jks",
                         app / "curseforge_key.txt"):
        if private_file.exists():
            private_file.unlink()

    print(f"Prepared Prism application identity; updated {changed_names} localized labels")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Usage: prepare_mojo.py PATH_TO_MOJO_CHECKOUT")
    try:
        prepare(Path(sys.argv[1]))
    except Exception as exc:
        print(f"prepare_mojo.py: {exc}", file=sys.stderr)
        raise SystemExit(1)
