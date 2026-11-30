
{
  description = "AtriumMC development environment";

  inputs = {
    nixpkgs.url = "github:NixOS/nixpkgs/nixpkgs-unstable";

    rust-overlay = {
      url = "github:oxalica/rust-overlay";
      inputs.nixpkgs.follows = "nixpkgs";
    };
  };

  outputs = { self, nixpkgs, rust-overlay }:
    let
      systems = [
        "x86_64-linux"
        "aarch64-linux"
        "x86_64-windows"
      ];

      forAllSystems = nixpkgs.lib.genAttrs systems;
    in
    {
      devShells = forAllSystems (system:
        let
          pkgs = import nixpkgs {
            inherit system;
            overlays = [ (import rust-overlay) ];
          };

          rustToolchain =
            pkgs.rust-bin.stable."1.100.1".default.override {
              extensions = [
                "rust-src"
                "rustfmt"
                "clippy"
              ];
            };
        in
        {
          default = pkgs.mkShell {
            packages = with pkgs; [
              jdk25
              rustToolchain
              git
              gcc
              gnumake
              pkg-config
            ];

            JAVA_HOME = "${pkgs.jdk25}";

            shellHook = ''
              export PATH="$JAVA_HOME/bin:$PATH"

              echo "AtriumMC Development Environment"
              echo "JDK: $(java -version 2>&1 | head -n 1)"
              echo "Rust: $(rustc --version)"
              echo "Cargo: $(cargo --version)"
            '';
          };
        });
    };
}
