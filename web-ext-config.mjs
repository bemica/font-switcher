// Shared options for every `web-ext` command (run, lint, build).
// See https://extensionworkshop.com/documentation/develop/web-ext-command-reference/
export default {
  sourceDir: "extension",
  artifactsDir: "web-ext-artifacts",
  ignoreFiles: ["js/*/cljs-runtime", "js/*/manifest.edn"],
};
