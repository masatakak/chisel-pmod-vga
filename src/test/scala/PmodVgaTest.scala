package pmodvga

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec

class PmodVgaTest extends AnyFlatSpec with ChiselScalatestTester {

  // Small timing for simulation only (not a real VGA mode)
  val t = VgaTiming(10, 2, 2, 2, 16, 6, 2, 2, 2, 12)
  val l = Layout(10, 6, 1, 1, 8, 4)   // not used in this case
  "PmodVga" should "pass" in {
    test(new PmodVga(t, l, useSprite = false)).withAnnotations(Seq(WriteVcdAnnotation)) { dut =>

      dut.clock.setTimeout(0)

      val line = new StringBuilder
      for (c <- 0 until 3) {
        println(s"frame:${c}")
        for (y <- 0 until t.vTotal) {
          line ++= dut.io.vsync.peek().litValue.toString
          line ++= ": "
          for (x <- 0 until t.hTotal) {
            line ++= dut.io.hsync.peek().litValue.toString
            dut.clock.step()
          }
          println(line)
          line.clear()
        }
      }
    }
  }
}
