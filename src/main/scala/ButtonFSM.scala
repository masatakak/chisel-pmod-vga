/*
 * This code is a minimal hardware described in Chisel.
 *
 * display VGA
 */
package pmodvga

import chisel3._
import chisel3.util._

/**
 * Button FSM
 */
class ButtonFSM extends Module {
  val io = IO(new Bundle {
    val buttonEvent = Input(Bool())
    val pulse = Input(Bool())
    val mode = Output(UInt(2.W))
  })

  // State
  /* btn state machine */
  object State extends ChiselEnum {
    val waiting, detect, mask = Value
  }
  import State._

  val stateReg = RegInit(State.waiting)
  val modeReg = RegInit(0.U(2.W))
  val countReg = RegInit(0.U(8.W))

  switch (stateReg) {
    is (State.waiting) {
      countReg := 0.U
      when (io.buttonEvent) {
        stateReg := State.detect
      }
    }
    is (State.detect) {
      when (io.pulse) {
        modeReg := modeReg + 1.U
        stateReg := State.mask
      }
    }
    is (State.mask) {
      when (io.pulse) {
        countReg := countReg + 1.U
      }
      when (countReg >= 64.U) {
        stateReg := State.waiting
      }
    }
  }

  io.mode := modeReg
}
