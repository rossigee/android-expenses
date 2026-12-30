#!/usr/bin/env node
/**
 * Publish the GitHub releases for the versions the Zapstore relay knows about.
 *
 * The Gitea release workflow signs the APK, uploads it to the Blossom CDN and
 * publishes the asset event that carries the APK's URL and hash. Both are
 * public, so the GitHub release can be created here without any credential
 * for the Gitea instance.
 *
 * A release that the Zapstore publish has not reached yet is skipped and
 * picked up by the next run: the Gitea release workflow publishes to the
 * relay a moment after the tag, and this job may run first.
 */

import { createHash } from "node:crypto";
import { execFileSync } from "node:child_process";
import { mkdtempSync, writeFileSync, chmodSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

const RELAY = process.env.ZAPSTORE_RELAY ?? "wss://relay.zapstore.dev";
const GITEA_REPO = process.env.GITEA_REPO ?? "git.golder.lan:rossg/android-expenses";
const PACKAGE_ID = process.env.ZAPSTORE_PACKAGE ?? "org.golder.expenses";
const PUBLISHER_PUBKEY =
  process.env.ZAPSTORE_PUBKEY ??
  "e3c6d9d514d74afe40ffbb93e659cb34d1c9a8bd1e84f60faae4525aa61423c9";
const ASSET_NAME = process.env.ZAPSTORE_ASSET_NAME ?? "expenses-release.apk";

/** Reads the tags of the Gitea repository. */
function giteaTags() {
  const output = execFileSync("git", ["ls-remote", "--tags", GITEA_REPO], {
    encoding: "utf8",
  });
  const tags = [];
  for (const line of output.split("\n")) {
    const match = line.match(/refs\/tags\/(v[^\s^{}]+)/);
    if (match) tags.push(match[1]);
  }
  return tags.sort();
}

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
      reject(new Error(`the relay did not answer within 60s`));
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

/** The download URL and the hash of the APK of one version. */
function assetFor(events, version) {
  for (const event of events) {
    if (tagOf(event, "i") !== PACKAGE_ID) continue;
    if (tagOf(event, "version") !== version) continue;
    const url = tagOf(event, "url");
    const hash = tagOf(event, "x");
    if (url && hash) return { url, hash };
  }
  return undefined;
}

async function releaseExists(tag) {
  try {
    execFileSync("gh", ["release", "view", tag], { stdio: "ignore" });
    return true;
  } catch {
    return false;
  }
}

async function main() {
  const tags = giteaTags();
  console.log(`${tags.length} tags in ${GITEA_REPO}`);

  const events = await assetEvents();
  console.log(`${events.length} asset events on ${RELAY}`);

  let published = 0;
  for (const tag of tags) {
    if (await releaseExists(tag)) continue;

    const version = tag.replace(/^v/, "");
    const asset = assetFor(events, version);
    if (!asset) {
      // The Zapstore publish for this version has not reached the relay yet.
      // The next run picks it up.
      console.log(`no asset event for ${version} yet, skipping ${tag}`);
      continue;
    }

    const workdir = mkdtempSync(join(tmpdir(), "zapstore-release-"));
    const apk = join(workdir, ASSET_NAME);
    const response = await fetch(asset.url);
    if (!response.ok) {
      throw new Error(`downloading ${asset.url} failed with ${response.status}`);
    }
    const bytes = Buffer.from(await response.arrayBuffer());
    const digest = createHash("sha256").update(bytes).digest("hex");
    if (digest !== asset.hash) {
      throw new Error(
        `the APK at ${asset.url} hashes to ${digest}, but the relay says ${asset.hash}`,
      );
    }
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
        `Release ${version}`,
        "--notes",
        `Expense Tracker ${version}.\n\nSigned release build (applicationId ${PACKAGE_ID}).\n\n` +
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
