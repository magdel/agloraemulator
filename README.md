# agloraemulator

[![License](https://img.shields.io/badge/license-MIT-green.svg)](https://github.com/magdel/agloraemulator/blob/main/LICENSE.txt)
[![Hits-of-Code](https://hitsofcode.com/github/magdel/agloraemulator?branch=main&label=Hits-of-Code)](https://hitsofcode.com/github/magdel/agloraemulator/view?branch=main&label=Hits-of-Code)

Emulator sends serial data as would AGLoRa device do to BLE.
Remote tracker positions are replayed from the [recorded NMEA track](src/main/resources/data/round1.txt).
Each replay update sends positions for three trackers in the selected protocol mode.
`PB9GLX23001` is 60 track points ahead of the configured tracker, and `PB9GLX23003` is 200 points ahead.
Both offsets wrap to the start at the end of the track.
The connected device (`PCEmulator`) sends an `AGLoRaM` status message every 3 seconds in either remote tracker protocol mode.
Its simulated GPS position stays 300 metres north of the first point in the recorded track.

See Full project (C++, PlatformIO): https://github.com/Udj13/AGLoRa-full/

Mobile client (Dart, Flutter): https://github.com/Udj13/AGLoRa-client-flutter

## Usage

The project builds with JDK 25 and the Gradle 9.9.4 wrapper.

In IntelliJ IDEA, open the project as a Gradle project. Set **Gradle JVM** to JDK 25
under **Settings → Build, Execution, Deployment → Build Tools → Gradle**, then run
**application → run** from the Gradle tool window. For terminal use, set `JAVA_HOME`
to JDK 25 and run `./gradlew run` (`.\gradlew.bat run` on Windows). The Gradle run
task supplies the native-access flag used by the serial-port library.

Enter the device ID and COM port, then click **Start**.

![Sample running view](docs/images/img.png)

## BLE adapter assembly

To send data use ready made modules like JDY-09 (AT-09) and USB-To-TTL (CH340) coupled together. See datasheet for your modules to connect properly. Connect to BLE module from phone
as you do to connect to device.

Front
![Assembly view 1](docs/images/assembly1.jpg)
Back
![Assembly view 2](docs/images/assembly2.jpg)


## Contributing

For simple bug reports and fixes, and feature requests, please simply use projects
[Issue Tracker](../../issues)

