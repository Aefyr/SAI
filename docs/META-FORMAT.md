# SAI Meta Format / SAI 元数据格式

[English](#english) | [简体中文](#简体中文)

## English

### Overview

Since version 3.10, SAI has been adding some meta information to the .apks files it exports. This article describes the format of that meta information.

Meta information consists of 3 files — `icon.png`, `meta.sai_v1.json` and `meta.sai_v2.json` — located in the root directory of a .apks file (which is simply a renamed ZIP archive).

### icon.png

`icon.png` is simply the icon of an app in PNG format; the image size depends on device DPI and it doesn't have to be any exact size.

### meta.sai_v1.json

`meta.sai_v1.json` is a text file with a JSON that contains some meta information about the app. It's named that way so it can easily be recognized and possibly updated later to v2 or something.

The JSON schema of the file is as follows (this isn't [a literal JSON](https://json-schema.org) schema though, since those are huge and this format is super simple), all elements are contained in the root element of the JSON:

```
package string — package of the app

label string — name/label of the app

version_code long — version code of the app

version_name string — version name of the app

export_timestamp long — time in milliseconds since Unix epoch to the moment this export has occurred
```

Here's an example of meta JSON, it's probably even easier to understand than the schema above:

```json
{
   "export_timestamp":1586784470720,
   "label":"GitHub",
   "package":"com.github.android",
   "version_code":73,
   "version_name":"1.1.0"
}
```

### meta.sai_v2.json

`meta.sai_v2.json` is a text file with a JSON that contains some meta information about the app. It's an updated version of the meta file that was introduced in SAI 4.0; it includes some additional information — whether the app is a split APK, the min and target SDK versions of the app, and a backup components array for managed backups.

The JSON schema of the file is as follows (this isn't [a literal JSON](https://json-schema.org) schema though, since those are huge and this format is super simple), all elements are contained in the root element of the JSON:

```
package string — package of the app

label string — name/label of the app

version_code long — version code of the app

version_name string — version name of the app

export_timestamp long — time in milliseconds since Unix epoch to the moment this export has occurred

split_apk boolean — true if the app is a split APK

meta_version long — version of this meta file

min_sdk long — minimal Android SDK version supported by the app

target_sdk long — target Android SDK version of the app

backup_components — array of backup component objects with the following structure:
    type string — type of this backup component

    size long — size in bytes of this backup component

    data optional string — optional data specific to this component
```

Here's an example of meta JSON, it's probably even easier to understand than the schema above:

```json
{
   "backup_components":[
      {
         "size":6223899,
         "type":"apk_files"
      }
   ],
   "export_timestamp":1591311108223,
   "split_apk":true,
   "label":"GitHub",
   "meta_version":2,
   "min_sdk":23,
   "package":"com.github.android",
   "target_sdk":29,
   "version_code":109,
   "version_name":"1.2.0"
}
```

## 简体中文

### 概览

从 3.10 版本开始，SAI 会在它导出的 .apks 文件中附加一些元信息。本文档描述这些元信息的格式。

元信息由 3 个文件组成：`icon.png`、`meta.sai_v1.json` 和 `meta.sai_v2.json`，它们位于 .apks 文件的根目录下（.apks 文件本质上就是重命名的 ZIP 压缩包）。

### icon.png

`icon.png` 就是应用图标，格式为 PNG；图片尺寸取决于设备 DPI，不要求是某个固定尺寸。

### meta.sai_v1.json

`meta.sai_v1.json` 是一个包含 JSON 的文本文件，里面记录了应用的一些元信息。之所以这样命名，是为了方便识别，也方便以后升级到 v2 或其他版本。

该文件的 JSON 结构如下（这不是严格意义上的 [JSON Schema](https://json-schema.org)，因为 JSON Schema 非常庞大，而这个格式非常简单），所有元素都位于 JSON 的根对象中：

```
package string — 应用包名

label string — 应用名称/标签

version_code long — 应用版本号（version code）

version_name string — 应用版本名称

export_timestamp long — 导出发生时刻距 Unix 纪元的毫秒数
```

下面是一个元数据 JSON 示例，应该比上面的结构说明更容易理解：

```json
{
   "export_timestamp":1586784470720,
   "label":"GitHub",
   "package":"com.github.android",
   "version_code":73,
   "version_name":"1.1.0"
}
```

### meta.sai_v2.json

`meta.sai_v2.json` 是一个包含 JSON 的文本文件，里面记录了应用的一些元信息。它是 SAI 4.0 引入的元数据文件的更新版本，额外包含了一些信息：应用是否为 split APK、应用的最低和目标 SDK 版本，以及用于托管备份的备份组件数组。

该文件的 JSON 结构如下（这不是严格意义上的 [JSON Schema](https://json-schema.org)，因为 JSON Schema 非常庞大，而这个格式非常简单），所有元素都位于 JSON 的根对象中：

```
package string — 应用包名

label string — 应用名称/标签

version_code long — 应用版本号（version code）

version_name string — 应用版本名称

export_timestamp long — 导出发生时刻距 Unix 纪元的毫秒数

split_apk boolean — 如果应用是 split APK 则为 true

meta_version long — 该元数据文件的版本

min_sdk long — 应用支持的最低 Android SDK 版本

target_sdk long — 应用的目标 Android SDK 版本

backup_components — 备份组件对象数组，每个对象的结构如下：
    type string — 该备份组件的类型

    size long — 该备份组件的字节大小

    data optional string — 该组件的可选附加数据
```

下面是一个元数据 JSON 示例，应该比上面的结构说明更容易理解：

```json
{
   "backup_components":[
      {
         "size":6223899,
         "type":"apk_files"
      }
   ],
   "export_timestamp":1591311108223,
   "split_apk":true,
   "label":"GitHub",
   "meta_version":2,
   "min_sdk":23,
   "package":"com.github.android",
   "target_sdk":29,
   "version_code":109,
   "version_name":"1.2.0"
}
```
