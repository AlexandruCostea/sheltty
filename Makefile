.DEFAULT_GOAL := help

# Two Gradle builds in the same folder break each other, so make -j must not run targets together.
.NOTPARALLEL:

.PHONY: help setup analyze format test coverage clean build buildRelease bundleRelease checkManifest checkFoss licenses checkLicenses checkNotices checkPaths checkReproducible run logs

CYAN  := \033[36m
GREEN := \033[32m
RESET := \033[0m

APP_ID := io.github.alexandrucostea.sheltty
RUST_NOTICES := legal/licenses/rust.txt
# Prints the Rust notices. --frozen: only local crate files are read, so the output is stable.
CARGO_ABOUT := cargo about generate --frozen --fail \
	--manifest-path sheltty-core/Cargo.toml --config about.toml about.hbs
ALLOWED_PERMISSIONS := android.permission.ACCESS_NETWORK_STATE \
	android.permission.REQUEST_DELETE_PACKAGES android.permission.BIND_APPWIDGET \
	android.permission.PACKAGE_USAGE_STATS $(APP_ID).DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION

help:
	@printf '$(CYAN)Available Make targets:$(RESET)\n'
	@printf '  $(GREEN)make help$(RESET)            - Show this help message\n'
	@printf '  $(GREEN)make setup$(RESET)           - Install the Rust toolchain, cargo-ndk, cargo-llvm-cov and cargo-about and check adb\n'
	@printf '  $(GREEN)make analyze$(RESET)         - Run cargo fmt --check, clippy, Android lint and ktlint\n'
	@printf '  $(GREEN)make format$(RESET)          - Format Rust and Kotlin code\n'
	@printf '  $(GREEN)make test$(RESET)            - Run Rust and Kotlin tests with their 100% coverage gates\n'
	@printf '  $(GREEN)make coverage$(RESET)        - Show Rust coverage with missing lines and build the Kotlin HTML report\n'
	@printf '  $(GREEN)make clean$(RESET)           - Clean Gradle and Rust build artifacts\n'
	@printf '  $(GREEN)make build$(RESET)           - Analyze, test, and build the debug APK\n'
	@printf '  $(GREEN)make buildRelease$(RESET)    - Analyze, test, and build the release APK (signed if keystore.properties exists)\n'
	@printf '  $(GREEN)make bundleRelease$(RESET)   - Analyze, test, and build the release App Bundle\n'
	@printf '  $(GREEN)make checkManifest$(RESET)   - Check the release build asks only for the allowed permissions\n'
	@printf '  $(GREEN)make checkFoss$(RESET)       - Check the release build has no Google/proprietary dependencies (F-Droid)\n'
	@printf '  $(GREEN)make licenses$(RESET)        - Write the Rust crate notices to $(RUST_NOTICES)\n'
	@printf '  $(GREEN)make checkLicenses$(RESET)   - Check the Rust crate notices are up to date\n'
	@printf '  $(GREEN)make checkNotices$(RESET)    - Check every release dependency group is in the Android notices\n'
	@printf '  $(GREEN)make checkPaths$(RESET)      - Check the release libraries hold no build machine paths\n'
	@printf '  $(GREEN)make checkReproducible$(RESET) - Build two copies of the working tree and compare the APKs\n'
	@printf '  $(GREEN)make run$(RESET)             - Install and start the app on the connected device\n'
	@printf '  $(GREEN)make logs$(RESET)            - Follow the app log on the connected device\n'

setup:
	@echo "Installing the pinned Rust toolchain..."
	cd rust && rustup toolchain install --no-self-update
	@if ! cargo ndk --version 2>/dev/null | grep -q '4\.1\.2'; then \
		echo "Installing cargo-ndk v4.1.2..."; \
		cargo install cargo-ndk --version 4.1.2 --locked; \
	else \
		echo "cargo-ndk v4.1.2 is already installed."; \
	fi
	@if ! cargo llvm-cov --version 2>/dev/null | grep -qx 'cargo-llvm-cov 0.9.4'; then \
		echo "Installing cargo-llvm-cov v0.9.4..."; \
		cargo install cargo-llvm-cov --version 0.9.4 --locked; \
	else \
		echo "cargo-llvm-cov v0.9.4 is already installed."; \
	fi
	@if ! cargo about --version 2>/dev/null | grep -qx 'cargo-about 0.9.3'; then \
		echo "Installing cargo-about v0.9.3..."; \
		cargo install cargo-about --version 0.9.3 --locked --features cli; \
	else \
		echo "cargo-about v0.9.3 is already installed."; \
	fi
	@# llvm-tools-preview comes from rust/rust-toolchain.toml, installed by the toolchain step above.
	@command -v adb >/dev/null || echo "adb is missing: install the Android SDK platform-tools (\$$ANDROID_HOME/platform-tools)"
	@echo "Fetching Rust project dependencies..."
	cd rust && cargo fetch --locked

analyze:
	cd rust && cargo fmt --check && cargo clippy --all-targets -- -D warnings
	./gradlew :app:lintDebug ktlintCheck

format:
	cd rust && cargo fmt
	./gradlew ktlintFormat

# Two 100% gates, both on logic only.
# Rust: every line of sheltty-core, with no ignore regex (cargo test runs inside llvm-cov).
# Kotlin (Kover): data/, domain/, state/ and theme/. It leaves out ui/ (composables, checked on the phone),
# platform/ (thin Android adapters that need a device), core/ (generated UniFFI code),
# MainActivity and R. Kotlin tests load the real Rust library and use hand-written fakes.
test:
	cd rust && cargo llvm-cov -p sheltty-core --fail-under-lines 100
	./gradlew :app:testDebugUnitTest :app:koverVerifyDebug

coverage:
	cd rust && cargo llvm-cov -p sheltty-core --show-missing-lines
	./gradlew :app:testDebugUnitTest :app:koverHtmlReportDebug
	@echo "Kotlin report: $(CURDIR)/app/build/reports/kover/htmlDebug/index.html"

clean:
	./gradlew clean
	cd rust && cargo clean

build: analyze test
	./gradlew :app:assembleDebug

# The APK is signed only when keystore.properties exists.
buildRelease: analyze test
	@$(MAKE) --no-print-directory checkLicenses checkNotices checkFoss
	./gradlew :app:assembleRelease
	@$(MAKE) --no-print-directory checkManifest checkPaths

bundleRelease: analyze test
	@$(MAKE) --no-print-directory checkLicenses checkNotices checkFoss
	./gradlew :app:bundleRelease
	@$(MAKE) --no-print-directory checkManifest

# Fails when the release APK asks for a permission outside ALLOWED_PERMISSIONS (INTERNET never passes).
checkManifest:
	@./gradlew -q :app:assembleRelease
	@[ -n "$$ANDROID_HOME" ] || { echo "ANDROID_HOME is not set: cannot find aapt2"; exit 1; }; \
	aapt2=$$(ls -d "$$ANDROID_HOME"/build-tools/*/aapt2 2>/dev/null | sort -V | tail -n 1); \
	[ -n "$$aapt2" ] || { echo "No aapt2 under $$ANDROID_HOME/build-tools"; exit 1; }; \
	apk=$$(ls app/build/outputs/apk/release/*.apk 2>/dev/null | head -n 1); \
	[ -n "$$apk" ] || { echo "No release APK under app/build/outputs/apk/release"; exit 1; }; \
	out=$$("$$aapt2" dump permissions "$$apk") \
		|| { echo "aapt2 failed: permissions not checked"; exit 1; }; \
	perms=$$(echo "$$out" | sed -n "s/^uses-permission: name='\([^']*\)'.*/\1/p"); \
	[ -n "$$perms" ] || { echo "No uses-permission line found: permissions not checked"; exit 1; }; \
	bad=""; \
	for p in $$perms; do \
		ok=0; \
		for a in $(ALLOWED_PERMISSIONS); do [ "$$p" = "$$a" ] && ok=1; done; \
		[ $$ok = 1 ] || bad="$$bad $$p"; \
	done; \
	if [ -n "$$bad" ]; then \
		printf '\033[31mPermissions outside the allowed list:\033[0m\n'; for p in $$bad; do echo "  $$p"; done; exit 1; \
	fi; \
	echo "Release permissions: only the allowed ones"

# Fails when the release runtime classpath holds a Google Play Services, ML Kit or Firebase
# artifact, which F-Droid's main repository rejects.
checkFoss:
	@deps=$$(./gradlew -q :app:dependencies --configuration releaseRuntimeClasspath) \
		|| { echo "$$deps"; echo "gradle failed: dependencies not checked"; exit 1; }; \
	found=$$(echo "$$deps" | grep -iE 'gms|mlkit|firebase|play-services|datatransport|odml' || true); \
	if [ -n "$$found" ]; then \
		printf '\033[31mProprietary dependencies in the release build:\033[0m\n'; echo "$$found"; exit 1; \
	fi; \
	echo "Release dependencies: no proprietary artifacts"

licenses:
	cd rust && $(CARGO_ABOUT) --output-file ../$(RUST_NOTICES)

# Fails when the committed Rust notices differ from what the current Cargo.lock gives.
checkLicenses:
	@cd rust && $(CARGO_ABOUT) --output-file /dev/stdout | diff -u ../$(RUST_NOTICES) - \
		|| { echo "$(RUST_NOTICES) is out of date or cargo-about failed: run make licenses"; exit 1; }
	@echo "Rust notices: up to date"

# Fails when a release dependency group has no line of its own in the Android notices.
checkNotices:
	@deps=$$(./gradlew -q :app:dependencies --configuration releaseRuntimeClasspath) \
		|| { echo "$$deps"; echo "gradle failed: notices not checked"; exit 1; }; \
	groups=$$(echo "$$deps" | sed -n 's/.*--- \([A-Za-z0-9_.-]*\):.*/\1/p' | sort -u); \
	[ -n "$$groups" ] || { echo "No dependency found: notices not checked"; exit 1; }; \
	missing=""; \
	for g in $$groups; do \
		grep -qxF "  $$g" legal/licenses/android.txt || missing="$$missing $$g"; \
	done; \
	if [ -n "$$missing" ]; then \
		printf '\033[31mGroups missing from legal/licenses/android.txt:\033[0m\n'; for g in $$missing; do echo "  $$g"; done; exit 1; \
	fi; \
	echo "Android notices: every release dependency group is listed"

# Fails when a native library of the release APK holds a path of the machine that built it.
# libjnidispatch.so comes prebuilt from JNA with its author's /home path, so only $$HOME counts there.
checkPaths:
	@./gradlew -q :app:assembleRelease
	@apk=$$(ls app/build/outputs/apk/release/*.apk 2>/dev/null | head -n 1); \
	[ -n "$$apk" ] || { echo "No release APK under app/build/outputs/apk/release"; exit 1; }; \
	[ -n "$$HOME" ] || { echo "HOME is not set: paths not checked"; exit 1; }; \
	libs=$$(unzip -Z1 "$$apk" 'lib/*.so') || { echo "No native library found: paths not checked"; exit 1; }; \
	bad=0; \
	for so in $$libs; do \
		case "$$so" in \
			*/libjnidispatch.so) set -- -e "$$HOME/" ;; \
			*) set -- -e "$$HOME/" -e /home/ -e /Users/ ;; \
		esac; \
		if unzip -p "$$apk" "$$so" | grep -aF "$$@" >/dev/null; then echo "Build machine path in $$so"; bad=1; fi; \
	done; \
	[ $$bad = 0 ] || exit 1; \
	echo "Native libraries: no build machine paths"

# Builds one snapshot of the working tree (no ignored files, so no build output or keystore) in two
# folders with different path lengths, and fails when the two unsigned APKs differ.
# The temporary folder is removed afterwards, also when a build fails.
checkReproducible:
	@tmp=$$(mktemp -d) || exit 1; \
	trap 'rm -rf "$$tmp"' EXIT; trap 'exit 130' INT TERM; \
	echo "Working in $$tmp"; \
	git ls-files -z -co --exclude-standard -- . ':!keystore.properties' ':!*.jks' ':!*.keystore' \
		| tar --null -T - -cf "$$tmp/tree.tar" || { echo "Could not copy the working tree"; exit 1; }; \
	for d in a a-much-longer-folder-name; do \
		mkdir -p "$$tmp/$$d/sheltty" && tar -xf "$$tmp/tree.tar" -C "$$tmp/$$d/sheltty" || exit 1; \
		echo "Building in $$tmp/$$d/sheltty..."; \
		(cd "$$tmp/$$d/sheltty" && ./gradlew -q --no-build-cache --no-configuration-cache :app:assembleRelease) || exit 1; \
		cp "$$tmp/$$d/sheltty/app/build/outputs/apk/release/app-release-unsigned.apk" "$$tmp/$$d.apk" || exit 1; \
	done; \
	if cmp "$$tmp/a.apk" "$$tmp/a-much-longer-folder-name.apk"; then \
		echo "Reproducible: the two release APKs are identical"; \
	else \
		echo "The APKs differ. Zip entries that differ (size, date, CRC, name):"; \
		unzip -v "$$tmp/a.apk" | sed 1d > "$$tmp/a.txt"; \
		unzip -v "$$tmp/a-much-longer-folder-name.apk" | sed 1d > "$$tmp/b.txt"; \
		diff "$$tmp/a.txt" "$$tmp/b.txt"; \
		exit 1; \
	fi

run: analyze test
	./gradlew :app:installDebug
	adb shell am start -n $(APP_ID)/.MainActivity

logs:
	adb logcat -s MainActivity AndroidRuntime
