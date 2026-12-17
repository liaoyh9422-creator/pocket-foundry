BUILD_TOOLS=31.0.0
# The SHA-256 of Pocket Foundry's signing certificate, which F-Droid accepts our APKs from and the release notes give.
CERTIFICATE=80fb22da531bd59b31ea485cb05162839cb588f76a470009dd1ad086e1c19301

prop() { sed -n "s/^$2=//p" "$1"; }

ndk_version() {
    if [ -n "${1:-}" ]; then
        git -C third_party/termux-x11 show "$(git rev-parse "$1:third_party/termux-x11"):lorie/version.gradle"
    else
        cat third_party/termux-x11/lorie/version.gradle
    fi | sed -n 's/.*termuxX11NdkVersion = "\(.*\)"/\1/p'
}
