package io.watchdog

import org.json.JSONObject
import scala.util.Try

object Test extends App {
  val body = new JSONObject(Watchdog.payload("wd_demo", "Buy", "/shop", Map("size" -> "S")))
  assert(body.getString("site") == "wd_demo")
  assert(body.getJSONArray("events").getJSONObject(0).getJSONObject("props").getString("size") == "S")
  assert(Try(Watchdog.payload("wd_demo", "é" * 41, "/", Map.empty)).isFailure)
  assert(Try(Watchdog.payload("wd_demo", "Buy", "/?x", Map.empty)).isFailure)
}
