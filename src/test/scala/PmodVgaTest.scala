package pmodvga

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import java.io.{File, PrintWriter}

class PmodVgaTest extends AnyFlatSpec with ChiselScalatestTester {

  // Small timing for simulation only (not a real VGA mode)
  val t = VgaTiming(10, 2, 2, 2, 16, 6, 2, 2, 2, 12)
  val l = Layout(10, 6, 1, 1, 8, 4)   // not used in this case
  "PmodVga" should "small video timing" in {
    test(new PmodVga(t, l, useSprite = false)).withAnnotations(Seq(WriteVcdAnnotation)){ dut =>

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

  val t1 = VgaTiming.presets("vga")
  val l1 = Layout.presets("vga")
  "PmodVga" should "VGA video timing" in {
    test(new PmodVga(t1, l1, useSprite = true))
      .withAnnotations(Seq(VerilatorBackendAnnotation)) { dut =>

      dut.clock.setTimeout(0)

      val dir = new File("test_run_dir", getTestName)

      for (c <- 0 until 3) {
        val w = new PrintWriter(new File(dir, s"vga_fram$c.ppm"))
        w.println(s"P3\n${t1.hDispWidth} ${t1.vDispWidth}\n255")

        for (y <- 0 until t1.vTotal) {
          for (x <- 0 until t1.hTotal) {
            if (x < t1.hDispWidth && y < t1.vDispWidth) {
              val r = dut.io.red.peek().litValue.toInt << 4
              val g = dut.io.green.peek().litValue.toInt << 4
              val b = dut.io.blue.peek().litValue.toInt << 4
              //img(y)(x) = (r, g, b)
              w.println(s"$r $g $b")
            }

            dut.clock.step()
          }
        }
        w.close
      }
    }
  }
}
