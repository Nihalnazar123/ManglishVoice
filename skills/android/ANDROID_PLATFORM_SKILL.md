# Skill: Android Platform & IME Engineering

## Purpose
Build reliable Android features, especially a system-wide keyboard using `InputMethodService`.

## Practices
- Use Android SDK APIs supported by the project's declared `minSdk`/`targetSdk`; verify behaviour against current Android documentation and actual devices.
- Implement the IME service in the manifest with `android.permission.BIND_INPUT_METHOD`, the `android.view.InputMethod` intent filter and an input-method metadata XML resource.
- Provide a clear onboarding path to Android Settings for enabling/selecting the keyboard; never attempt to silently enable it.
- Use `onStartInput`, `onStartInputView`, `onFinishInput`, `onFinishInputView`, `onWindowShown`, `onWindowHidden` and `onDestroy` appropriately. Avoid retaining Activity references in the service.
- Use `currentInputConnection` only when valid and re-check it immediately before editing.
- Inspect `EditorInfo` input type and flags. Disable voice capture in password/sensitive fields and handle numeric/email/URI fields appropriately.
- Respect `imeOptions` and editor action IDs. Use `performEditorAction` when appropriate; only use newline when that is the expected action.
- Keep UI work on the main thread; perform recognition/network work off the main thread and return results safely.
- Check recognizer availability and on-device capability at runtime; device support varies.
- Handle configuration, process/service recreation and permission denial gracefully.

## Validation
Test enable/select, app switching, editor switching, keyboard hide/show, rotation/recreation, supported third-party editors, password fields, multi-line fields and all relevant Android API levels/devices.
