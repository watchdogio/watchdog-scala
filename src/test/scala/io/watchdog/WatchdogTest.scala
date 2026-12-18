package io.watchdog

import org.json.JSONObject
import scala.util.Try

class WatchdogTest {
  @org.junit.jupiter.api.Test
  def wireFormat(): Unit = {
    val body = new JSONObject(Watchdog.payload("wd_demo", "Buy", "/shop", Map("size" -> "S")))
    assert(body.getString("site") == "wd_demo")
    assert(body.getJSONArray("events").getJSONObject(0).getJSONObject("props").getString("size") == "S")
    assert(Try(Watchdog.payload("wd_demo", "é" * 41, "/", Map.empty)).isFailure)
    assert(Try(Watchdog.payload("wd_demo", "Buy", "/?x", Map.empty)).isFailure)
    assert(Try(Watchdog("http://example.org", "site")).isFailure)
    val tracker = Watchdog("https://example.org/in", "site")
    assert(Try(tracker.send("Buy", "/#private")).isFailure)
  }
}
