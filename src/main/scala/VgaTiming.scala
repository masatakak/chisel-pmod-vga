package pmodvga

case class VgaTiming (
  hDispWidth  : Int,
  hFrontPorch : Int,
  hSyncWidth  : Int,
  hBackPorch  : Int,
  hTotal      : Int,
  vDispWidth  : Int,
  vFrontPorch : Int,
  vSyncWidth  : Int,
  vBackPorch  : Int,
  vTotal      : Int
) {
}

object VgaTiming {
  val presets: Map[String, VgaTiming] = Map(
    "vga"  -> VgaTiming(  640,  16,  96,  48,  800,  480, 10, 2, 33,  525 ),
    "svga" -> VgaTiming(  800,  40, 128,  88, 1056,  600,  1, 4, 23,  628 ),
    "xga"  -> VgaTiming( 1024,  24, 136, 160, 1344,  768,  3, 6, 29,  806 ),
    "hd"   -> VgaTiming( 1280, 110,  40, 220, 1650,  720,  5, 5, 20,  750 ),
    "fhd"  -> VgaTiming( 1920,  88,  44, 148, 2200, 1080,  4, 5, 36, 1125 )
  )
}



