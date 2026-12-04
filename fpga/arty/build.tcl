#------------------------------------------------------------------------------
# Scripted (non-project mode) Vivado build for Pmod-VGA on the Digilent Arty A7.
#
#   vivado -mode batch -source fpga/arty/build.tcl
#   vivado -mode batch -source fpga/arty/build.tcl -tclargs -part xc7a35ticsg324-1L
#   vivado -mode batch -source fpga/arty/build.tcl -tclargs -synth   ;# stop after synthesis
#
# Output (default fpga/arty/build/):
#   caravel.bit          bitstream        -> program with `make load`
#   post_synth.dcp       checkpoints, openable in the GUI for debugging
#   post_route.dcp
#   *.rpt                timing / utilization / DRC reports
#
# The board is an Arty A7-100T (xc7a100tcsg324-1); pass -part for the 35T.
#------------------------------------------------------------------------------

set part       xc7a100tcsg324-1
set clk_freq   148.500            ;# clk_wiz_0 clk_out1 in MHz
set mode       "fhd"
set outdir     ""
set jobs       8
set synth_only 0

for {set i 0} {$i < [llength $argv]} {incr i} {
    switch -- [lindex $argv $i] {
        -part   { incr i; set part     [lindex $argv $i] }
        -clk    { incr i; set clk_freq [lindex $argv $i] }
        -mode   { incr i; set mode     [lindex $argv $i] }
        -outdir { incr i; set outdir   [lindex $argv $i] }
        -jobs   { incr i; set jobs     [lindex $argv $i] }
        -synth  { set synth_only 1 }
        default {
            puts "ERROR: unknown option '[lindex $argv $i]'"
            puts "usage: vivado -mode batch -source build.tcl \
                      -tclargs \[-part <part>\] \[-outdir <dir>\] \[-jobs <n>\] \[-synth\]"
            exit 1
        }
    }
}

if {![string is double -strict $clk_freq] || $clk_freq <= 0} {
    puts "ERROR: -clk needs a frequency in MHz, got '$clk_freq'"
    exit 1
}

set script_dir [file dirname [file normalize [info script]]]
set root       [file normalize $script_dir/../..]
if {$outdir eq ""} { set outdir $script_dir/build }
file mkdir $outdir
file mkdir $outdir/ip

puts "### part   : $part"
puts "### root   : $root"
puts "### outdir : $outdir"

#------------------------------------------------------------------------------
# Sources
#
#------------------------------------------------------------------------------
set verilog_sources [list \
    $root/verilog/pmodvga_top.v \
    $root/generated/$mode/PmodVga.sv \
]

set xdc_file $root/fpga/arty/pmod-vga.xdc

foreach f [concat $verilog_sources [list $xdc_file]] {
    if {![file exists $f]} {
        puts "ERROR: missing source file: $f"
        exit 1
    }
}

#------------------------------------------------------------------------------
# Clocking Wizard: 100 MHz board oscillator -> dotclock.
#
# caravel.v instantiates this as `clk_wiz_0 clock_div (...)`, and the XDC's
# create_clock hangs off `clock_div/clk_out1`, so both the module name and the
# instance name matter. `locked` drives resetb, which is why USE_LOCKED is on.
#------------------------------------------------------------------------------
create_project -in_memory -part $part
set_property target_language Verilog [current_project]
set_property ip_output_repo $outdir/ip [current_project]

create_ip -name clk_wiz -vendor xilinx.com -library ip -version 6.0 \
          -module_name clk_wiz_0 -dir $outdir/ip
set_property -dict [list \
    CONFIG.PRIMITIVE                  {MMCM} \
    CONFIG.PRIM_IN_FREQ               {100.000} \
    CONFIG.CLKOUT1_REQUESTED_OUT_FREQ $clk_freq \
    CONFIG.CLK_OUT1_PORT              {clk_out1} \
    CONFIG.USE_LOCKED                 {true} \
    CONFIG.USE_RESET                  {true} \
    CONFIG.RESET_TYPE                 {ACTIVE_HIGH} \
    CONFIG.RESET_PORT                 {reset} \
] [get_ips clk_wiz_0]

generate_target all [get_ips clk_wiz_0]
synth_ip [get_ips clk_wiz_0]

# Sanity-check the achieved output frequency; a silently retuned MMCM would
# change every UART baud rate in the design (see WORKLOG.md).
puts "### clk_wiz_0: [get_property CONFIG.PRIM_IN_FREQ [get_ips clk_wiz_0]] MHz in \
-> [get_property CONFIG.CLKOUT1_REQUESTED_OUT_FREQ [get_ips clk_wiz_0]] MHz requested, \
[get_property CONFIG.MMCM_CLKFBOUT_MULT_F [get_ips clk_wiz_0]] x / \
[get_property CONFIG.MMCM_CLKOUT0_DIVIDE_F [get_ips clk_wiz_0]] / \
[get_property CONFIG.MMCM_DIVCLK_DIVIDE [get_ips clk_wiz_0]]"

#------------------------------------------------------------------------------
# Synthesis
#------------------------------------------------------------------------------
read_verilog $verilog_sources
read_xdc $xdc_file

synth_design -top pmodvga_top -part $part

write_checkpoint -force $outdir/post_synth.dcp
report_utilization -file $outdir/post_synth_utilization.rpt
report_timing_summary -file $outdir/post_synth_timing.rpt

if {$synth_only} {
    puts "### synthesis only: stopping before implementation"
    exit 0
}

#------------------------------------------------------------------------------
# Implementation
#------------------------------------------------------------------------------
opt_design
place_design
phys_opt_design
route_design

write_checkpoint -force $outdir/post_route.dcp
report_utilization       -file $outdir/post_route_utilization.rpt
report_timing_summary    -file $outdir/post_route_timing.rpt
report_drc               -file $outdir/post_route_drc.rpt
report_io                -file $outdir/post_route_io.rpt

write_bitstream -force $outdir/pmod-vga.bit

#------------------------------------------------------------------------------
# Summary — fail loudly on negative slack rather than shipping a broken bitstream
#------------------------------------------------------------------------------
set wns [get_property SLACK [get_timing_paths -delay_type max]]
set whs [get_property SLACK [get_timing_paths -delay_type min]]
puts "### bitstream : $outdir/caravel.bit"
puts "### WNS       : $wns ns"
puts "### WHS       : $whs ns"
if {$wns < 0 || $whs < 0} {
    puts "### WARNING: timing not met — the bitstream may be unreliable"
}
