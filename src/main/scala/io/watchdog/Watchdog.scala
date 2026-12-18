package io.watchdog

import java.net.URI
import java.net.http.{HttpClient, HttpRequest, HttpResponse}
import java.nio.charset.StandardCharsets.UTF_8
import java.time.Duration
import org.json.{JSONArray, JSONObject}
import scala.jdk.CollectionConverters._
import scala.jdk.FutureConverters._
import scala.concurrent.{ExecutionContext, Future}

object Watchdog {
  private val client = HttpClient.newBuilder()
    .followRedirects(HttpClient.Redirect.NEVER)
    .connectTimeout(Duration.ofSeconds(5)).build()

  private[watchdog] def payload(site: String, name: String, path: String,
                                props: Map[String, String]): String = {
    require(props.forall { case (key, value) => key != null && value != null })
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

  /** Create a client with a fixed HTTPS endpoint. */
  def apply(endpoint: String, site: String): Watchdog = new Watchdog(endpoint, site)

  /** One-off blocking call retained for existing integrations. */
  def send(endpoint: String, site: String, name: String, path: String,
           props: Map[String, String] = Map.empty): Int =
    apply(endpoint, site).send(name, path, props)
}

/** Immutable client using a shared JDK HTTP connection pool. */
final class Watchdog private (endpoint: String, site: String) {
  private val uri = URI.create(endpoint)
  require(uri.getScheme == "https" && uri.getHost != null && uri.getUserInfo == null)
  require(uri.getQuery == null && uri.getFragment == null)
  require(!site.isBlank && !site.exists(_.isControl))

  private def request(name: String, path: String, props: Map[String, String]): HttpRequest =
    HttpRequest.newBuilder(uri)
      .timeout(Duration.ofSeconds(10))
      .header("Content-Type", "text/plain;charset=UTF-8")
      .header("User-Agent", "WatchdogScala/1")
      .POST(HttpRequest.BodyPublishers.ofString(Watchdog.payload(site, name, path, props))).build()

  /** Send an event on the calling thread. */
  def send(name: String, path: String, props: Map[String, String] = Map.empty): Int =
    Watchdog.client.send(request(name, path, props), HttpResponse.BodyHandlers.discarding()).statusCode()

  /** Validate synchronously and return the eventual HTTP response status. */
  def track(name: String, path: String, props: Map[String, String] = Map.empty)
           (implicit ec: ExecutionContext): Future[Int] =
    Watchdog.client.sendAsync(request(name, path, props), HttpResponse.BodyHandlers.discarding())
      .asScala.map(_.statusCode())

  def pageview(path: String)(implicit ec: ExecutionContext): Future[Int] = track("pageview", path)
}
