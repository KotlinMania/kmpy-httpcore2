# kmpy-httpcore2

Kotlin Multiplatform transliteration scaffold for [httpcore2 `v2.18.0`][upstream].

- **Upstream archive**: `httpcore2-2.18.0.tar.gz`
- **SHA-256**: `b1214ec379c7f96d8c7c587fb4d7fe13489c399899705c2f2d99a1a1051d3e18`
- **License**: `BSD-3-Clause`
- **Kotlin namespace**: `io.github.kotlinmania.httpcore2`
- **Package source root**: `tmp/httpcore2-2.18.0/httpcore2/` (32 package `.py` modules)
- **Upstream source inventory (excl. tests/docs)**: 32 `.py`
- **Sibling `kmpy-*` dependencies**: `kmpy-h11`, `kmpy-truststore`

## Transliteration & Verification

```sh
./scripts/regenerate-python.sh
./scripts/regenerate-python.sh --check
./gradlew test
./gradlew build
```

[upstream]: https://github.com/pydantic/httpx2/blob/main/src/httpcore2
