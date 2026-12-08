# Pmod VGA Demo in Chisel

This is a demo for the [Pmod VGA](https://digilent.com/reference/pmod/pmodvga/), written to learn Chisel.
It runs on the Arty A7.
It is based on [Digilent's demo](https://digilent.com/reference/programmable-logic/arty-a7/demos/pmod-vga).
The Arty A7 XDC file is a modified version of the file provided by Digilent.

[日本語版 (Japanese)](README_JP.md)

## What the Demo Does

It shows an image on a VGA display without using a frame buffer.
Features:

* A UFO moves around the center of the screen and changes direction when it hits the edge.
* Several display sizes are supported (Full HD, HD, XGA, SVGA, VGA).
* Pressing BTN0 switches the background. There are 4 background patterns.

## Development Environment

This project is developed on the following environment. On Windows or macOS, adjust the steps to suit your environment.

* Ubuntu 24.04 LTS

## Setup

This project uses two environments.

### Chisel Development in Dev Containers

Everything needed for Chisel development is set up in a Dev Container.
Visual Studio Code is required.

### FPGA (Arty A7) Development on the Host

Vivado is required for the Arty A7 side.
Because you need to install Vivado yourself, this part is done on the host.
The following software was used.
Adept is used to load the bit file into the FPGA, but it is optional.

* Vivado
* [Digilent Adept](https://digilent.com/reference/software/adept/) (optional)

### Running on Real Hardware

You need:

* FPGA: Arty A7 (Arty A7-100T by default; for the 35T, see below)
* Pmod VGA
* A display with a VGA input

The Pmod VGA uses two Pmod connectors. Plug it into **JB** and **JC** on the Arty A7
(see the pin assignments in `fpga/arty/pmod-vga.xdc`).

## How to Build and Run

This project supports several display modes (Full HD, HD, XGA, SVGA, VGA).
The default display mode is Full HD (1920x1080).
Makefiles are provided; please look at them for details.

Each display mode has its own mode name for the Chisel build and needs its own pixel clock on the FPGA.

| Display mode | Mode name | Resolution | Pixel clock | `make` targets | Tested on hardware |
|---|---|---|---|---|---|
| Full HD | `fhd` | 1920x1080 | 148.5 MHz (default) | `sbt-fhd`, `arty-fhd` | Yes |
| HD | `hd` | 1280x720 | 74.25 MHz | none | Yes |
| XGA | `xga` | 1024x768 | 64.99584 MHz | `xga` in `Makefile-sbt` and `Makefile-arty` | Yes |
| SVGA | `svga` | 800x600 | 39.79 MHz | none | Yes |
| VGA | `vga` | 640x480 | 25.2 MHz | `sbt-vga`, `arty-vga` | Yes |

For modes without a `make` target, run the commands directly (example for HD):

```shell
# In the Dev Container
sbt "runMain pmodvga.PmodVga hd"
# On the host
vivado -mode batch -source ./fpga/arty/build.tcl -tclargs -clk 74.25 -mode hd
```

### Building the Chisel Code

The Chisel build runs in the Dev Container.
Start Visual Studio Code and run "Dev Containers: Reopen in Container".

For Full HD, `sbt run` elaborates the design.
On success, the generated SystemVerilog file is written to `generated/fhd`.

```shell
sbt run
```

For VGA, use the following command.
On success, the generated SystemVerilog file is written to `generated/vga`.

```shell
sbt "runMain pmodvga.PmodVga vga"
```

With the Makefile, use the following.
These targets first check that they are running inside the Dev Container.

```shell
make sbt-fhd
make sbt-vga
```

### Testing the Chisel Code

Currently there is only a test for the display timing.
It checks the timing using very small values (10x6 visible area, 16 clocks per line, 12 lines per frame).
The sprite is turned off in this test (`useSprite = false`).
Run it with:

```shell
sbt test
# or
make sbt-test
```

The output looks like the following.
It covers 3 frames, and each frame starts with its number, such as `frame:0`.
On each line, the left column is the VSYNC value and the right side shows the HSYNC values for one line.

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

Note that the test currently only prints the values. It does not compare them with expected values (`expect`).

### Building the FPGA Bit File

The FPGA build, which uses the generated Verilog, must run on the host (outside the container).
With the Makefile:

For Full HD:

```shell
make arty-fhd
```

For VGA:

```shell
make arty-vga
```

The bit file is written to `fpga/arty/build/pmod-vga.bit`.

By default, `build.tcl` targets the Arty A7-100T (`xc7a100tcsg324-1`).
For the Arty A7-35T, pass `-part`:

```shell
vivado -mode batch -source ./fpga/arty/build.tcl -tclargs -part xc7a35ticsg324-1L
```

### Checking on Real Hardware

To load the bit file into the Arty A7:

```shell
make arty-load
```

Plug the Pmod VGA into JB and JC on the Arty A7, and connect it to the display with a VGA cable.
If you see the moving UFO, it works.

## Changing the Sprite Image

The UFO image is loaded from `image/ufo-simple-64x32.rgb`.
This is a 64x32-pixel raw RGB file: no header, 3 bytes (R, G, B) per pixel, 6144 bytes in total.
It is read during the Chisel build, and the top 4 bits of each color are used.

You can make it from a PNG file with ImageMagick:

```shell
magick ufo.png -background black -alpha remove -resize 64x32! -depth 8 image/ufo-simple-64x32.rgb
```

If the file is not 6144 bytes, the build stops with an error.
After changing the image, run the Chisel build again.

## Repository Contents

### Folder Structure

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

### Source Code Structure

The source code is organized as follows.
PmodVga generates the display timing (HSYNC, VSYNC) from the VgaTiming settings.
It also combines the background color and the sprite, and outputs them as RGB data.
Layout defines, for each display mode, the area where the UFO (sprite) moves.
Sprite moves the UFO inside the area given by Layout and outputs its image data.
ButtonFSM detects BTN0 presses and switches the background.

![Source code structure](./doc/image/pmod-vga.drawio.svg)

### VGA Output Timing

The display timing is shown below.
To support each display mode, the parameters in the figure are stored as VgaTiming presets.
This lets you choose the display mode at build time.

![](./doc/image/vga-timing.drawio.svg)

## Open Items

The following have not been checked or done yet:

* Simulation at the real display sizes (Only VGA size test is done)
* Comparing test results with expected values (`expect`)
