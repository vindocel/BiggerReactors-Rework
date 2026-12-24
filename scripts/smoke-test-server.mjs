import { spawn, spawnSync } from "node:child_process";
import { copyFileSync, mkdirSync, mkdtempSync, readFileSync, statSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { basename, join, resolve } from "node:path";
import { setTimeout as delay } from "node:timers/promises";

const [minecraft, jar] = process.argv.slice(2);
if (!minecraft || !jar) throw new Error("Usage: node scripts/smoke-test-server.mjs <Minecraft version> <distribution JAR>");
const artifact = resolve(jar);
if (!statSync(artifact).isFile()) throw new Error(`Expected a distribution JAR file: ${artifact}`);
const properties = readFileSync(join("versions", minecraft, "gradle.properties"), "utf8");
const neoVersion = properties.match(/^neo_version=([\d.]+)$/m)?.[1];
const javaVersion = properties.match(/^java_version=(\d+)$/m)?.[1];
if (!neoVersion || !javaVersion) throw new Error("Missing NeoForge or Java pin");
const steelframeVersion = readFileSync("gradle.properties", "utf8").match(/^steelframe_version=(\S+)$/m)?.[1];
if (!steelframeVersion) throw new Error("Missing steelframe_version in gradle.properties");

const windows = process.platform === "win32";
const javaHome = process.env[`JAVA_HOME_${javaVersion}_X64`];
const java = javaHome ? join(javaHome, "bin", windows ? "java.exe" : "java") : "java";
const cwd = mkdtempSync(join(process.env.RUNNER_TEMP || tmpdir(), "biggerreactors-server-"));
const installer = `neoforge-${neoVersion}-installer.jar`;
console.log(`Dedicated server working directory: ${cwd}`);

function run(command, args, timeout) {
    const result = spawnSync(command, args, { cwd, stdio: "inherit", timeout });
    if (result.error) throw result.error;
    if (result.status !== 0) throw new Error(`${command} exited with status ${result.status}`);
}

run(windows ? "curl.exe" : "curl", [
    "--fail", "--silent", "--show-error", "--location", "--retry", "3", "--retry-max-time", "90",
    "--max-time", "90", `https://maven.neoforged.net/releases/net/neoforged/neoforge/${neoVersion}/${installer}`,
    "-o", installer,
], 180_000);
run(java, ["-jar", installer, "--installServer"], 300_000);

mkdirSync(join(cwd, "mods"), { recursive: true });
copyFileSync(artifact, join(cwd, "mods", basename(artifact)));
// Steelframe Lib is a required dependency; the server takes the jar from the library's GitHub release.
const steelframeJar = `steelframe-${minecraft}-${steelframeVersion}.jar`;
run(windows ? "curl.exe" : "curl", [
    "--fail", "--silent", "--show-error", "--location", "--retry", "3", "--retry-max-time", "90",
    "--max-time", "90", `https://github.com/vindocel/Steelframe/releases/download/v${steelframeVersion}/${steelframeJar}`,
    "-o", join("mods", steelframeJar),
], 180_000);
writeFileSync(join(cwd, "eula.txt"), "eula=true\n");
writeFileSync(join(cwd, "server.properties"), "server-ip=127.0.0.1\nserver-port=0\nview-distance=3\nsimulation-distance=3\n");
writeFileSync(join(cwd, "user_jvm_args.txt"), "-Xmx2G\n");

const platformArgs = windows ? "win_args.txt" : "unix_args.txt";
const argsFile = `@libraries/net/neoforged/neoforge/${neoVersion}/${platformArgs}`;
const server = spawn(java, ["@user_jvm_args.txt", argsFile, "nogui"], { cwd, stdio: ["pipe", "pipe", "pipe"] });
let log = "";
for (const [input, output] of [[server.stdout, process.stdout], [server.stderr, process.stderr]]) {
    input.setEncoding("utf8");
    input.on("data", chunk => {
        log += chunk;
        output.write(chunk);
    });
}
server.stdin.on("error", error => {
    if (error.code !== "EPIPE") console.error(error);
});

let exitStatus;
const closed = new Promise(resolve => {
    server.once("error", error => { exitStatus = error.message; resolve(); });
    server.once("close", (code, signal) => { exitStatus ??= code ?? signal; resolve(); });
});
try {
    const deadline = Date.now() + 150_000;
    while (exitStatus === undefined && !/Done \([\d.]+s\)! For help/.test(log) && Date.now() < deadline) {
        await delay(250);
    }
    if (exitStatus !== undefined || !/Done \([\d.]+s\)! For help/.test(log)) {
        throw new Error(`Dedicated server did not become ready (exit: ${exitStatus ?? "timeout"})`);
    }
    if (!/BiggerReactors-Rework\s+\S+\s+\(biggerreactorsrework\)/.test(log)) {
        throw new Error("The running server did not report BiggerReactors-Rework in its mod list");
    }
    server.stdin.end("stop\n");
    const shutdownDeadline = Date.now() + 30_000;
    while (exitStatus === undefined && Date.now() < shutdownDeadline) await delay(250);
    if (exitStatus !== 0) throw new Error(`Dedicated server did not stop cleanly (exit: ${exitStatus ?? "timeout"})`);
} finally {
    if (exitStatus === undefined) server.kill("SIGKILL");
    await closed;
}
