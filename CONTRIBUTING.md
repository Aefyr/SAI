# Contributing / 参与贡献

[English](#english) | [简体中文](#简体中文)

## English

### Translations

Please don't create pull requests for translations, instead, use [SAI's Crowdin](https://polychromaticfox.crowdin.com/split-apks-installer). Shoot me a message there to add a new language to target languages.

### Reporting bugs

[Open an issue](https://github.com/Aefyr/SAI/issues/new?labels=bug) and describe the bug including steps to reproduce it.

Please don't report installer errors as bugs unless you're fairly sure it is a bug, because most of those are actual device/ROM/archive related errors and not bugs.

### Suggesting features

[Open an issue](https://github.com/Aefyr/SAI/issues/new?labels=enhancement) describing the feature you want and your reasoning for it.

### Code

Fork SAI's repo, include your changes and create a pull request.

Please consider the following:
- You should describe what your changes do in the pull request description.
- SAI uses MVVM architecture (well, for the most part), so, make sure your code works with it.
- You should format your code with Android Studio's reformat code feature with only the "Optimize imports" options checked before committing it.

## 简体中文

### 翻译

请不要直接为翻译创建 pull request，请改用 [SAI 的 Crowdin](https://polychromaticfox.crowdin.com/split-apks-installer)。如果想添加新的目标语言，可以在 Crowdin 上给我发消息。

### 反馈 bug

请[提交 issue](https://github.com/Aefyr/SAI/issues/new?labels=bug)，并描述 bug 以及复现步骤。

除非你相当确定这是 bug，否则请不要把安装器报错当成 bug 上报，因为这类报错大多其实是设备、ROM 或压缩包相关的问题，而不是 bug。

### 功能建议

请[提交 issue](https://github.com/Aefyr/SAI/issues/new?labels=enhancement)，描述你希望添加的功能以及理由。

### 代码

Fork SAI 的仓库，加入你的修改并创建 pull request。

请考虑以下几点：
- 应该在 pull request 描述中说明你的修改做了什么。
- SAI 使用 MVVM 架构（至少大部分是），因此请确保你的代码能与它配合。
- 提交前请使用 Android Studio 的 Reformat Code 功能格式化代码，并且只勾选 "Optimize imports" 选项。
