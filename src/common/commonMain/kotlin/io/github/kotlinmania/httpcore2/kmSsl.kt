// upstream-python: httpcore2 v2.18.0 httpcore2-2.18.0/httpcore2/_ssl.py
package io.github.kotlinmania.httpcore2

import io.github.kotlinmania.kmpy.lang.PyOs
import io.github.kotlinmania.kmpy.lang.PyOsPath
import io.github.kotlinmania.kmpy.lang.PyPlatform
import io.github.kotlinmania.kmpy.lang.PyRegex
import io.github.kotlinmania.kmpy.lang.pyTruth
import io.github.kotlinmania.rustls.enums.ProtocolVersion
import io.github.kotlinmania.truststore.DefaultVerifyPaths
import io.github.kotlinmania.truststore.PROTOCOL_TLS_CLIENT
import io.github.kotlinmania.truststore.SSLContext
import io.github.kotlinmania.truststore.VERIFY_X509_PARTIAL_CHAIN
import io.github.kotlinmania.truststore.VERIFY_X509_STRICT
import io.github.kotlinmania.truststore.createDefaultContext
import io.github.kotlinmania.truststore.getDefaultVerifyPaths

// Mirrors `truststore`'s Linux fallbacks for when OpenSSL's compiled-in paths are unusable:
// https://github.com/sethmlarson/truststore/blob/0714f72a739d182cdb8502f4e1bb4cf7ebfe4eb5/src/truststore/_openssl.py#L8-L19
val CA_FILE_CANDIDATES: List<String> =
    listOf(
        "/etc/ssl/cert.pem",
        "/etc/pki/ca-trust/extracted/pem/tls-ca-bundle.pem",
        "/etc/pki/tls/cert.pem",
        "/etc/ssl/certs/ca-certificates.crt",
        "/etc/ssl/ca-bundle.pem",
    )

// `_trust_env` is internal to `httpx2`; drop it with the Linux branch below once sethmlarson/truststore#213 ships.
// py name: default_ssl_context
// py parameter: _trust_env -> kmTrustEnv
fun defaultSslContext(kmTrustEnv: Boolean = true): SSLContext {
    var cafile: String? = null
    if (kmTrustEnv && !(((PyOs.environ.get("SSL_CERT_FILE")).also { cafile = it })).isNullOrEmpty()) {
        return createDefaultContext(cafile = cafile)
    }
    var capath: String? = null
    if (kmTrustEnv && !(((PyOs.environ.get("SSL_CERT_DIR")).also { capath = it })).isNullOrEmpty()) {
        return createDefaultContext(capath = capath)
    }
    if (PyPlatform.system() in listOf("Windows", "Darwin")) {
        return SSLContext(PROTOCOL_TLS_CLIENT).also {
            it.minimumVersion = ProtocolVersion.Tlsv12
            it.maximumVersion = ProtocolVersion.Tlsv13
        }
    }
    // `truststore` re-adds verify paths per handshake, which OpenSSL < 3.4 accumulates (sethmlarson/truststore#212).
    val ctx = SSLContext(PROTOCOL_TLS_CLIENT)
    ctx.minimumVersion = ProtocolVersion.Tlsv12
    ctx.maximumVersion = ProtocolVersion.Tlsv13
    ctx.verifyFlags = ctx.verifyFlags or (VERIFY_X509_PARTIAL_CHAIN or VERIFY_X509_STRICT)
    // Compiled-in paths, since `set_default_verify_paths()` would read `SSL_CERT_*`.
    val paths: DefaultVerifyPaths = getDefaultVerifyPaths()
    cafile = (if (PyOsPath.isfile(paths.opensslCafile)) paths.opensslCafile else null)
    capath = (if (PyOsPath.isdir(paths.opensslCapath)) paths.opensslCapath else null)
    val currentCapath: String? = capath
    if (currentCapath != null && !(pyTruth(cafile))) {
        if (!(PyOs.listdir(currentCapath).any { f -> (PyRegex.fullmatch("[0-9a-fA-F]{8}\\.\\d", f) != null) })) {
            capath = null
        }
    }
    if (!(pyTruth(cafile)) && !(pyTruth(capath))) {
        cafile =
            CA_FILE_CANDIDATES
                .asSequence()
                .filter(PyOsPath::isfile)
                .iterator()
                .let { iter -> if (iter.hasNext()) iter.next() else null }
    }
    if (pyTruth((if (pyTruth(cafile)) cafile else capath))) {
        ctx.loadVerifyLocations(cafile, capath)
    }
    return ctx
}
