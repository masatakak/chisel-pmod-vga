package pmodvga

case class Layout (
  dispW  : Int,    // Display Width
  dispH  : Int,    // Display Height
  areaX  : Int,    // X ordinary top left of object moving area
  areaY  : Int,    // y ordinary top left of object moving area
  areaW  : Int,    // Width of object moving area
  areaH  : Int     // Height of object moving area
) {
}

object Layout {
  val presets: Map[String, Layout] = Map(
    "vga"  -> Layout(  640,   480,  160,  120,  320,  240 ),
    "svga" -> Layout(  800,   600,  200,  150,  400,  300 ),
    "xga"  -> Layout( 1024,   768,  256,  192,  512,  384 ),
    "hd"   -> Layout( 1280,   720,  320,  180,  640,  360 ),
    "fhd"  -> Layout( 1920,  1080,  480,  270,  960,  540 )
  )
}



