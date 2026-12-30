#!/usr/bin/env node
/**
 * Publish the GitHub releases for the versions the Zapstore relay knows about.
 *
 * The Gitea release workflow signs the APK, uploads it to the Blossom CDN and
 * publishes the asset event that carries the APK's URL and hash. Both are
 * public, so the GitHub release can be created here without any credential
 * for the Gitea instance.
 *
 * The versions come from the relay rather than from the Gitea tags: the relay
 * is reachable from here and the Gitea instance is not. The tag of a version
 * is the version with a "v" in front, which is the convention the release
 * workflow uses.
 *
 * A release whose asset event has not reached the relay yet is skipped and
 * picked up by the next run.
 */

import { createHash } from "node:crypto";
import { execFileSync } from "node:child_process";
import { mkdtempSync, writeFileSync, chmodSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

const RELAY = process.env.ZAPSTORE_RELAY ?? "wss://relay.zapstore.dev";
const PACKAGE_ID = process.env.ZAPSTORE_PACKAGE ?? "org.golder.expenses";
const PUBLISHER_PUBKEY =
  process.env.ZAPSTORE_PUBKEY ??
  "e3c6d9d514d74afe40ffbb93e659cb34d1c9a8bd1e84f60faae4525aa61423c9";
const ASSET_NAME = process.env.ZAPSTORE_ASSET_NAME ?? "expenses-release.apk";

/**
 * Asks the relay for the asset events of this publisher.
 *
 * A kind 3063 event carries the package, the version, the APK's URL and its
 * hash. The relay answers with EOSE when it has sent everything it has.
 */
function assetEvents() {
  return new Promise((resolve, reject) => {
    const events = [];
    const socket = new WebSocket(RELAY);
    const timer = setTimeout(() => {
      socket.close();
      reject(new Error("the relay did not answer within 60s"));
    }, 60_000);

    socket.addEventListener("open", () => {
      socket.send(
        JSON.stringify([
          "REQ",
          "mirror",
          { kinds: [3063], authors: [PUBLISHER_PUBKEY], limit: 200 },
        ]),
      );
    });

    socket.addEventListener("message", (message) => {
      let parsed;
      try {
        parsed = JSON.parse(message.data);
      } catch {
        return;
      }
      if (parsed[0] === "EVENT" && parsed[2]) events.push(parsed[2]);
      if (parsed[0] === "EOSE") {
        clearTimeout(timer);
        socket.close();
        resolve(events);
      }
    });

    socket.addEventListener("error", (event) => {
      clearTimeout(timer);
      reject(new Error(`the relay connection failed: ${event.message ?? "unknown error"}`));
    });
  });
}

function tagOf(event, name) {
  const tag = event.tags?.find((t) => t[0] === name);
  return tag ? tag[1] : undefined;
}

/**
 * The download URL and the hash of the APK of every version the relay knows.
 *
 * A version can have more than one asset event - the relay keeps the events
 * of earlier releases - so the one with the highest version wins. The version
 * string is compared as a list of numbers, so 0.5.9 sorts before 0.5.10.
 */
function assetsByVersion(events) {
  const byVersion = new Map();
  for (const event of events) {
    if (tagOf(event, "i") !== PACKAGE_ID) continue;
    const version = tagOf(event, "version");
    const url = tagOf(event, "url");
    const hash = tagOf(event, "x");
    if (!version || !url || !hash) continue;
    const known = byVersion.get(version);
    if (!known || compareVersions(version, known.version) > 0) {
      byVersion.set(version, { version, url, hash });
    }
  }
  return byVersion;
}

function compareVersions(a, b) {
  const left = a.split(".").map((part) => Number.parseInt(part, 10) || 0);
  const right = b.split(".").map((part) => Number.parseInt(part, 10) || 0);
  for (let index = 0; index < Math.max(left.length, right.length); index++) {
    const difference = (left[index] ?? 0) - (right[index] ?? 0);
    if (difference !== 0) return difference;
  }
  return 0;
}

function releaseExists(tag) {
  try {
    execFileSync("gh", ["release", "view", tag], { stdio: "ignore" });
    return true;
  } catch {
    return false;
  }
}

async function download(url) {
  const response = await fetch(url);
  if (!response.ok) {
    throw new Error(`downloading ${url} failed with ${response.status}`);
  }
  return Buffer.from(await response.arrayBuffer());
}

async function main() {
  const events = await assetEvents();
  const assets = assetsByVersion(events);
  console.log(`${assets.size} versions of ${PACKAGE_ID} on ${RELAY}`);

  let published = 0;
  for (const asset of [...assets.values()].sort((a, b) => compareVersions(a.version, b.version))) {
    const tag = `v${asset.version}`;
    if (releaseExists(tag)) continue;

    const bytes = await download(asset.url);
    const digest = createHash("sha256").update(bytes).digest("hex");
    if (digest !== asset.hash) {
      throw new Error(
        `the APK at ${asset.url} hashes to ${digest}, but the relay says ${asset.hash}`,
      );
    }

    const workdir = mkdtempSync(join(tmpdir(), "zapstore-release-"));
    const apk = join(workdir, ASSET_NAME);
    writeFileSync(apk, bytes);
    chmodSync(apk, 0o644);

    execFileSync(
      "gh",
      [
        "release",
        "create",
        tag,
        apk,
        "--title",
        `Release ${asset.version}`,
        "--notes",
        `Expense Tracker ${asset.version}.\n\nSigned release build (applicationId ${PACKAGE_ID}).\n\n` +
          `Source of truth: git.golder.lan/rossg/android-expenses (tag ${tag}).\n` +
          `This GitHub repository is the published copy the Zapstore catalog reads.`,
      ],
      { stdio: "inherit" },
    );
    published += 1;
  }

  console.log(`published ${published} releases`);
}

main().catch((error) => {
  process.stderr.write(`${error.message}\n`);
  process.exitCode = 1;
});
