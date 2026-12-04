# ChiselによるPmod VGAのデモ

Chiselの学習用に[Pmod VGA](https://digilent.com/reference/pmod/pmodvga/)のデモを作成しました。
Arty A7の上で動作します。
[Digilentのデモ](https://digilent.com/reference/programmable-logic/arty-a7/demos/pmod-vga)を参考にしました。
Arty A7のXDCファイルは、Digilentが提供しているファイルを修正して使用しました。

[English](README.md)

## デモの内容

フレームバッファを使用せずにVGAに画面を表示します。
以下の機能があります。

* 画面中央でUFOが動く。境界にぶつかったら方向を反転
* 複数の表示サイズに対応(フルHD, HD, XGA, SVGA, VGA)
* BTN0の押下により、背景を切り替える。背景は4パターン

## 開発環境

以下の環境で開発しています。Windows, Macの場合は、環境に合わせて修正してください。

* Ubuntu 24.04 LTS


## 準備

このプロジェクトは以下の2つの環境で開発しています。

### Dev ContainersでのChiselの開発

Chiselの開発に必要な環境をDev Containersで実現しました。
Visual Studio Codeが必要になります。

### ホスト環境でのFPGA(Arty A7)の開発

Arty A7側の開発には、Vivadoが必要になります。
Vivadoは各自で用意していただく必要があるため、ホスト側での開発にしています。
開発に使用したソフトウェアは以下の通りです。
Adeptは、FPGAにビットファイルをロードするために使用していますが、必須ではありません。

* Vivado
* [Digilent Adept](https://digilent.com/reference/software/adept/) (option)

### 実機での動作確認

以下が必要になります。

* FPGA: Arty A7 (デフォルトはArty A7-100T。35Tの場合は後述)
* Pmod VGA
* VGAインタフェースのあるディスプレイ

Pmod VGAは2つのPmodコネクタを使用します。Arty A7の**JB**と**JC**に接続してください
(`fpga/arty/pmod-vga.xdc`のピン割り当て)。

## 進め方

このプロジェクトでは複数の表示モード(フルHD, HD, XGA, SVGA, VGA)に対応しています。
デフォルトの表示モードは、フルHD(1920x1080)にしています。
Makefileを用意していますので、中身を確認してください。

表示モードごとに、Chiselのビルドで指定するモード名と、FPGAで必要なピクセルクロックが異なります。

| 表示モード | モード名 | 解像度 | ピクセルクロック | `make`ターゲット | 実機確認 |
|---|---|---|---|---|---|
| フルHD | `fhd` | 1920x1080 | 148.5 MHz (デフォルト) | `sbt-fhd`, `arty-fhd` | 済 |
| HD | `hd` | 1280x720 | 74.25 MHz | なし | 済 |
| XGA | `xga` | 1024x768 | 64.99584 MHz | `Makefile-sbt`, `Makefile-arty`の`xga` | 済 |
| SVGA | `svga` | 800x600 | 39.79 MHz | なし | 済 |
| VGA | `vga` | 640x480 | 25.2 MHz | `sbt-vga`, `arty-vga` | 済 |

`make`ターゲットがないモードは、以下のように直接実行します(HDの例)。

```shell
# Dev Container内
sbt "runMain pmodvga.PmodVga hd"
# ホスト
vivado -mode batch -source ./fpga/arty/build.tcl -tclargs -clk 74.25 -mode hd
```

### Chiselのビルド

Chiselのビルドは、Dev Containerの環境で行います。
Visual Studio Codeを実行後、"Dev Containers: Reopen in Container"を実行してください。


フルHDの場合、`sbt run`でエラボレートできます。
正常に実行されると、`generated/fhd`に生成されたSystemVerilogファイルが格納されます。

```shell
sbt run
```

VGAの場合のコマンドは、以下となります。
正常に実行されると、`generated/vga`に生成されたSystemVerilogファイルが格納されます。

```shell
sbt "runMain pmodvga.PmodVga vga"
```

Makefileを使用する場合は、以下となります。
これらのターゲットは、Dev Container内で実行されているかを確認してから実行します。

```shell
make sbt-fhd
make sbt-vga
```

### Chiselのテスト

現時点では、表示タイミングのテストコードのみです。
表示のタイミングを小さい値(表示領域10x6, 1ライン16クロック, 1フレーム12ライン)にして確認します。
このテストでは、スプライトを無効(`useSprite = false`)にしています。
以下のコマンドで実行します。

```shell
sbt test
# または
make sbt-test
```

結果は以下のように出力されます。
3フレーム分を出力し、各フレームの先頭に`frame:0`のようにフレーム番号が出力されます。
各行の左側にVSYNCの値、右側に1ライン分のHSYNCの値が出力されます。

```
frame:0
1: 1111111111110011
1: 1111111111110011
1: 1111111111110011
1: 1111111111110011
1: 1111111111110011
1: 1111111111110011
1: 1111111111110011
1: 1111111111110011
0: 1111111111110011
0: 1111111111110011
1: 1111111111110011
1: 1111111111110011
frame:1
...
```

なお、現時点のテストは値を出力するだけで、期待値との比較(`expect`)は行っていません。

### FPGAのビットファイルの作成

生成されたVerilogを使用したFPGAのビルドは、ホスト環境(コンテナの外)で行う必要があります。
Makefileを使用する場合は、以下となります。

フルHDの場合

```shell
make arty-fhd
```

VGAの場合

```shell
make arty-vga
```

ビットファイルは`fpga/arty/build/pmod-vga.bit`に出力されます。

`build.tcl`はデフォルトでArty A7-100T(`xc7a100tcsg324-1`)を対象にしています。
Arty A7-35Tの場合は、`-part`を指定してください。

```shell
vivado -mode batch -source ./fpga/arty/build.tcl -tclargs -part xc7a35ticsg324-1L
```

### 実機での確認

ビットファイルをArty A7にロードする場合は、以下となります。

```shell
make arty-load
```

Pmod VGAをArty A7のJBとJCに接続し、VGAケーブルでディスプレイに接続します。
UFOが動く画面が表示されればOKです。

## スプライト画像の変更

UFOの画像は、`image/ufo-simple-64x32.rgb`から読み込んでいます。
このファイルは64x32ピクセルのRAW RGB形式(ヘッダなし、1ピクセルあたりR, G, Bの3バイト、合計6144バイト)です。
Chiselのビルド時に読み込まれ、各色の上位4ビットが使用されます。

PNGファイルからは、ImageMagickで以下のように作成できます。

```shell
magick ufo.png -background black -alpha remove -resize 64x32! -depth 8 image/ufo-simple-64x32.rgb
```

ファイルサイズが6144バイトでない場合は、ビルド時にエラーになります。
画像を変更した後は、Chiselのビルドからやり直してください。

## リポジトリの内容

### フォルダ構成

```
.
├── LICENSE
├── Makefile
├── Makefile-arty
├── Makefile-sbt
├── README.md
├── README_JP.md
├── build.sbt
├── doc
│   └── image                      # Figures used in README
├── fpga
│   └── arty
│       ├── build.tcl              # Vivado build tcl script
│       └── pmod-vga.xdc           # Constraints
├── image
│   └── ufo-simple-64x32.rgb       # Sprite image (RGB format, used now)
├── project
│   └── build.properties
├── src
│   ├── main
│   │   └── scala
│   │       ├── ButtonFSM.scala
│   │       ├── Layout.scala
│   │       ├── PmodVga.scala
│   │       ├── Sprite.scala
│   │       └── VgaTiming.scala
│   └── test
│       └── scala
│           └── PmodVgaTest.scala
└── verilog
    └── pmodvga_top.v
```

### ソースコードの構成

ソースコードの構成は以下の通りです。
PmodVgaは、VgaTimingの設定をもとに表示タイミング(HSYNC, VSYNC)を生成します。
また、背景色とスプライトを合成してRGBデータとして出力します。
Layoutは、表示モードごとにUFO(スプライト)が動く領域を定義しています。
Spriteは、Layoutで指定された領域内でUFOを動かし、その画像データを出力します。
ButtonFSMは、BTN0の押下を検知して、背景色を切り替えます。

![ソースコードの構成](./doc/image/pmod-vga.drawio.svg)

### VGA出力のタイミングについて

表示タイミングは以下のようになっています。
各々の表示モードに対応するため、図のパラメータをVgaTimingのプリセットに設定しています。
これにより、ビルド時に表示モードを指定することができます。

![](./doc/image/vga-timing.drawio.svg)

## 積み残し

以下が未確認・未対応です。

* Verilator によるシミュレーション
* 実際のサイズでのシミュレーション
* テストでの期待値の比較(`expect`)
