package io.watchdog

import java.net.URI
import java.net.http.{HttpClient, HttpRequest, HttpResponse}
import java.nio.charset.StandardCharsets.UTF_8
import java.time.Duration
import org.json.{JSONArray, JSONObject}
import scala.jdk.CollectionConverters._

object Watchdog {
  private val client = HttpClient.newBuilder()
    .followRedirects(HttpClient.Redirect.NEVER)
    .connectTimeout(Duration.ofSeconds(5)).build()

  private[watchdog] def payload(site: String, name: String, path: String,
                                props: Map[String, String]): String = {
    val fields = new JSONObject(props.asJava)
    require(!site.isBlank && !name.isBlank && name.getBytes(UTF_8).length <= 80)
    require(path.startsWith("/") && path.getBytes(UTF_8).length <= 1024)
    require(!path.contains("?") && !path.contains("#") && !(name + path).exists(_.isControl))
    require(fields.toString.getBytes(UTF_8).length <= 2048)
    val event = new JSONObject().put("name", name).put("path", path).put("props", fields)
    val body = new JSONObject().put("site", site).put("events", new JSONArray().put(event)).toString
    require(body.getBytes(UTF_8).length <= 32768)
    body
  }

  def send(endpoint: String, site: String, name: String, path: String,
           props: Map[String, String] = Map.empty): Int = {
    val uri = URI.create(endpoint)
    require(uri.getScheme == "https" && uri.getHost != null && uri.getUserInfo == null)
    require(uri.getQuery == null && uri.getFragment == null)
    val request = HttpRequest.newBuilder(uri)
      .timeout(Duration.ofSeconds(10))
      .header("Content-Type", "text/plain;charset=UTF-8")
      .header("User-Agent", "WatchdogScala/1")
      .POST(HttpRequest.BodyPublishers.ofString(payload(site, name, path, props))).build()
    client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode()
  }
}
