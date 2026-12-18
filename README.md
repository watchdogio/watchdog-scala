# Watchdog for Scala

[![GitHub v0.1.1](https://img.shields.io/badge/GitHub-v0.1.1-24292f)](https://github.com/watchdogio/watchdog-scala/releases/tag/v0.1.1) [![Maven Central pending](https://img.shields.io/badge/Maven%20Central-pending-966100)](#install)

A Scala 2.13 client with immutable properties and nonblocking Futures backed by the JDK HTTP client.

## Install

Maven Central publication is pending. [Download the v0.1.1 source](https://github.com/watchdogio/watchdog-scala/archive/refs/tags/v0.1.1.zip), extract it and run `mvn install` in the extracted directory with Maven 3.9 and JDK 17. Add `resolvers += Resolver.mavenLocal` to `build.sbt` so sbt can resolve the local artifact.

Use Scala 2.13.18 with JDK 17+. In `build.sbt` add the dependency below. The double percent selects the matching binary suffix.

```scala
libraryDependencies += "io.watchdog" %% "watchdog-scala" % "0.1.1"
```

The Maven artifact ID is `watchdog-scala_2.13`.

## Record a view and an action

Use your public site ID and your own [first-party HTTPS endpoint](https://watchdog.io/docs/first-party#wire-contract-for-any-server). Keep the proxy key on the server. Run these calls only after consent.

```scala
import io.watchdog.Watchdog
import scala.concurrent.{ExecutionContext, Future}

final class Catalog(implicit ec: ExecutionContext) {
  private val client = Watchdog("https://example.org/insights", "wd_YOUR_SITE_ID")

  def visible(): Future[Int] = client.pageview("/catalog")

  def onSort(): Future[Int] =
    client.track("SortChanged", "/catalog", Map("sort" -> "price"))
}
```

Pass your framework’s execution context. In Play, return the future to the action or compose it with `map` and `flatMap`. Validation can throw `IllegalArgumentException` before a future is returned. A transport failure fails the future. Handle these separately from non-202 HTTP statuses.

For a worker or standalone tool, `client.send("SortChanged", "/catalog")` blocks until the response arrives. `Watchdog.send(endpoint, site, name, path)` is still available.

## What gets counted

Send one `pageview` per visible screen change. A custom action such as `SortChanged` counts separately and does not extend the five-minute online window. Use stable paths like `/catalog` without queries, fragments or customer IDs. Properties are stored in your archive. Leave personal information out.

Names must be nonblank and fit in 80 UTF-8 bytes. Paths start with `/` and fit in 1,024 bytes. Serialized properties have a 2,048-byte limit. The entire request must fit in 32,768 bytes.

| Result | How to handle it |
| --- | --- |
| 202 | Accepted. Check the screen or action in Real-time. |
| 204 | Dropped. Do not retry. |
| 400 or 413 | Check field names, types and UTF-8 sizes. |
| 403 or 404 | Check your site ID, proxy route, key and origin policy. |
| Other status or transport failure | Delivery is uncertain. Replaying the event can double count it. |

Requests describe the device making the call. Native apps usually omit `Origin`. For strict websites, use a separate app site with relaxed origins. Never fabricate an origin. For server-side forwarding, follow the [proxy rules](https://watchdog.io/docs/first-party) to preserve visitor attribution. See the [collection guide](https://watchdog.io/docs/native-apps) for the wire format.

## Development

Run `mvn clean verify` with Maven 3.9 and JDK 17. The build runs the offline tests and creates binary, sources and API documentation JARs.

## License

[MIT](https://github.com/watchdogio/watchdog-scala/blob/v0.1.1/LICENSE) · Copyright 2026 Watchdog.io
