/* Minimal top level for the Chisel pmod-vga.
  Wire reset to 0. */

module pmodvga_top(
  input clk,
  input rst_n,
  input btn0,
  input btn1,
  output vga_hs_0,
  output vga_vs_0,
  output [3:0] vga_r,
  output [3:0] vga_b,
  output [3:0] vga_g,
  output dbg_out0,
  output dbg_out1,
  output dbg_out2
);

  wire clk_vga;
  wire hsync;
  wire vsync;
  wire [3:0] red;
  wire [3:0] green;
  wire [3:0] blue;
  wire locked;

  assign vga_hs_0 = hsync;
  assign vga_vs_0 = vsync;
  assign vga_r = red;
  assign vga_b = blue;
  assign vga_g = green;

  assign dbg_out0 = hsync;
  assign dbg_out1 = vsync;
  assign dbg_out2 = clk_vga;

  PmodVga crtc(
    .clock(clk_vga),
    .reset(~rst_n),
    .io_btn0(btn0),
    .io_btn1(btn1),
    .io_hsync(hsync),
    .io_vsync(vsync),
    .io_red(red),
    .io_green(green),
    .io_blue(blue)
  );

  clk_wiz_0 pll(
    .clk_out1(clk_vga),
    .reset(~rst_n),
	  .clk_in1(clk),
    .locked(locked)
  );

endmodule
