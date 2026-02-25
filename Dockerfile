FROM debian:bookworm-slim

RUN apt-get update && apt-get install -y --no-install-recommends unzip \
    && rm -rf /var/lib/apt/lists/*

# vtracer v0.6.4
ADD https://github.com/visioncortex/vtracer/releases/download/0.6.4/vtracer-x86_64-unknown-linux-musl.tar.gz /tmp/vtracer.tar.gz
RUN tar -xzf /tmp/vtracer.tar.gz -C /usr/local/bin/ \
    && chmod +x /usr/local/bin/vtracer \
    && rm /tmp/vtracer.tar.gz

# svg2gcode v0.0.17
ADD https://github.com/sameer/svg2gcode/releases/download/cli-v0.0.17/svg2gcode_cli-v0.0.17_x86_64-unknown-linux-musl.zip /tmp/svg2gcode.zip
RUN unzip -j /tmp/svg2gcode.zip svg2gcode -d /usr/local/bin/ \
    && chmod +x /usr/local/bin/svg2gcode \
    && rm /tmp/svg2gcode.zip

# Verify
RUN vtracer --version && svg2gcode --version
