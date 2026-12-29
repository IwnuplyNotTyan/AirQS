{
  description = "AirQS Android build environment";

  inputs = {
    nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";
    nixpkgs-x86_64-darwin.url = "github:NixOS/nixpkgs/nixpkgs-26.05-darwin";
  };

  outputs = { self, nixpkgs, nixpkgs-x86_64-darwin }:
    let
      systems = [ "x86_64-darwin" "aarch64-darwin" ];
      pkgsFor = system:
        if system == "x86_64-darwin"
        then nixpkgs-x86_64-darwin.legacyPackages.${system}
        else nixpkgs.legacyPackages.${system};
      forAllSystems = f: nixpkgs.lib.genAttrs systems (system: f (pkgsFor system));
      deps = "/Volumes/silly/airqs-deps";
      mkAirqsShell = pkgs:
        let
          packages = with pkgs; [
            jdk17
            gradle_9
            android-tools
            curl
            unzip
            git
            bashInteractive
          ];
          path = pkgs.lib.makeBinPath packages;
        in
        builtins.derivation {
          name = "airqs-devshell";
          system = pkgs.stdenv.hostPlatform.system;
          outputs = [ "out" ];
          builder = "${pkgs.bash}/bin/bash";
          args = [ "-c" "exit 0" ];

          PATH = path;
          JAVA_HOME = "${pkgs.jdk17}";
          AIRQS_DEPS = deps;
          ANDROID_HOME = "${deps}/android-sdk";
          ANDROID_SDK_ROOT = "${deps}/android-sdk";
          GRADLE_USER_HOME = "${deps}/gradle-home";
          ANDROID_USER_HOME = "${deps}/android-user-home";

          shellHook = ''
            mkdir -p "$GRADLE_USER_HOME" "$ANDROID_USER_HOME"
            export PATH="$ANDROID_HOME/platform-tools:$PATH"
          '';
        };
    in
    {
      devShells = forAllSystems (pkgs: {
        default = mkAirqsShell pkgs;
      });
    };
}
