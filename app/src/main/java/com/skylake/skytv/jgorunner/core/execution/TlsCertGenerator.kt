package com.skylake.skytv.jgorunner.core.execution

import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.math.BigInteger
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Security
import java.security.cert.X509Certificate
import java.util.Date
import java.util.Enumeration
import java.util.concurrent.TimeUnit

import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.GeneralName
import org.bouncycastle.asn1.x509.GeneralNames
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo
import org.bouncycastle.cert.X509CertificateHolder
import org.bouncycastle.cert.X509v3CertificateBuilder
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509ExtensionUtils
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.ContentSigner
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder

object TlsCertificateManager {

    private const val TAG = "TlsCertificateManager"

    private const val CERT_FILE_NAME = "cert.pem"
    private const val KEY_FILE_NAME = "key.pem"
    private const val IP_FILE_NAME = "tls_ip.txt"

    private const val VALIDITY_DAYS = 365L

    data class CertificateFiles(
        val certificate: File,
        val privateKey: File,
        val ipAddress: String
    )

    /**
     * Returns valid TLS certificate files for the current LAN IP.
     *
     * A new certificate is generated when:
     * - No certificate exists
     * - No private key exists
     * - Certificate is expired
     * - The device's LAN IP changed
     */
    fun getOrCreateCertificate(context: Context): CertificateFiles? {
        return try {
            ensureBouncyCastle()

            val currentIp = getLocalIpv4Address()

            if (currentIp == null) {
                Log.w(TAG, "Could not determine local IPv4 address")
                return null
            }

            Log.d(TAG, "Current LAN IP: $currentIp")

            val certFile = File(context.filesDir, CERT_FILE_NAME)
            val keyFile = File(context.filesDir, KEY_FILE_NAME)
            val ipFile = File(context.filesDir, IP_FILE_NAME)

            val existingIp = if (ipFile.exists()) {
                ipFile.readText().trim()
            } else {
                null
            }

            val certificateValid =
                certFile.exists() &&
                        keyFile.exists() &&
                        isCertificateValid(certFile)

            val ipMatches = existingIp == currentIp

            if (certificateValid && ipMatches) {
                Log.d(TAG, "Existing TLS certificate is still valid")

                return CertificateFiles(
                    certificate = certFile,
                    privateKey = keyFile,
                    ipAddress = currentIp
                )
            }

            Log.i(
                TAG,
                "Generating new TLS certificate. " +
                        "certificateValid=$certificateValid, " +
                        "ipMatches=$ipMatches"
            )

            generateCertificate(
                certFile = certFile,
                keyFile = keyFile,
                ipAddress = currentIp
            )

            ipFile.writeText(currentIp)

            CertificateFiles(
                certificate = certFile,
                privateKey = keyFile,
                ipAddress = currentIp
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create TLS certificate", e)
            null
        }
    }

    private fun ensureBouncyCastle() {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(BouncyCastleProvider())
        }
    }

    private fun generateCertificate(
        certFile: File,
        keyFile: File,
        ipAddress: String
    ) {
        val keyPairGenerator =
            KeyPairGenerator.getInstance("RSA", "BC")

        keyPairGenerator.initialize(2048)

        val keyPair = keyPairGenerator.generateKeyPair()

        val now = System.currentTimeMillis()

        val notBefore = Date(now - TimeUnit.MINUTES.toMillis(5))

        val notAfter = Date(
            now + TimeUnit.DAYS.toMillis(VALIDITY_DAYS)
        )

        val serialNumber = BigInteger(
            160,
            java.security.SecureRandom()
        )

        val subject = X500Name(
            "CN=$ipAddress"
        )

        val publicKeyInfo =
            SubjectPublicKeyInfo.getInstance(
                keyPair.public.encoded
            )

        val certificateBuilder =
            JcaX509v3CertificateBuilder(
                subject,
                serialNumber,
                notBefore,
                notAfter,
                subject,
                keyPair.public
            )

        val extensionUtils =
            JcaX509ExtensionUtils()

        certificateBuilder.addExtension(
            org.bouncycastle.asn1.x509.Extension.basicConstraints,
            true,
            org.bouncycastle.asn1.x509.BasicConstraints(true)
        )

        certificateBuilder.addExtension(
            org.bouncycastle.asn1.x509.Extension.subjectKeyIdentifier,
            false,
            extensionUtils.createSubjectKeyIdentifier(
                publicKeyInfo
            )
        )

        /*
         * Important:
         *
         * Modern browsers verify the IP address against
         * Subject Alternative Name (SAN), not just CN.
         *
         * Therefore the current LAN IP is explicitly added
         * as an IP SAN.
         */
        val sanNames = arrayOf(
            GeneralName(
                GeneralName.iPAddress,
                ipAddress
            ),
            GeneralName(
                GeneralName.dNSName,
                "localhost"
            )
        )

        certificateBuilder.addExtension(
            org.bouncycastle.asn1.x509.Extension.subjectAlternativeName,
            false,
            GeneralNames(sanNames)
        )

        val signer: ContentSigner =
            JcaContentSignerBuilder("SHA256withRSA")
                .build(keyPair.private)

        val certificateHolder: X509CertificateHolder =
            certificateBuilder.build(signer)

        val certificate: X509Certificate =
            JcaX509CertificateConverter()
                .getCertificate(certificateHolder)

        certificate.verify(keyPair.public)

        writeCertificatePem(
            certificate,
            certFile
        )

        writePrivateKeyPem(
            keyPair,
            keyFile
        )

        Log.i(
            TAG,
            "Generated TLS certificate for $ipAddress"
        )
    }

    private fun writeCertificatePem(
        certificate: X509Certificate,
        file: File
    ) {
        val base64 =
            android.util.Base64.encodeToString(
                certificate.encoded,
                android.util.Base64.NO_WRAP
            )

        val pem = buildString {
            append("-----BEGIN CERTIFICATE-----\n")

            base64.chunked(64).forEach {
                append(it)
                append('\n')
            }

            append("-----END CERTIFICATE-----\n")
        }

        FileOutputStream(file).use {
            it.write(pem.toByteArray(Charsets.US_ASCII))
        }
    }

    private fun writePrivateKeyPem(
        keyPair: KeyPair,
        file: File
    ) {
        val base64 =
            android.util.Base64.encodeToString(
                keyPair.private.encoded,
                android.util.Base64.NO_WRAP
            )

        val pem = buildString {
            append("-----BEGIN PRIVATE KEY-----\n")

            base64.chunked(64).forEach {
                append(it)
                append('\n')
            }

            append("-----END PRIVATE KEY-----\n")
        }

        FileOutputStream(file).use {
            it.write(pem.toByteArray(Charsets.US_ASCII))
        }
    }

    private fun isCertificateValid(
        certificateFile: File
    ): Boolean {
        return try {
            val certificateFactory =
                java.security.cert.CertificateFactory
                    .getInstance("X.509")

            val certificate =
                certificateFile.inputStream().use {
                    certificateFactory.generateCertificate(it)
                } as X509Certificate

            certificate.checkValidity()

            true
        } catch (e: Exception) {
            Log.w(
                TAG,
                "Existing certificate is invalid",
                e
            )

            false
        }
    }

    /**
     * Finds a non-loopback IPv4 address.
     *
     * This normally returns the phone/Android TV's
     * Wi-Fi/LAN address such as:
     *
     * 192.168.1.50
     */
    private fun getLocalIpv4Address(): String? {
        return try {
            val interfaces: Enumeration<NetworkInterface> =
                NetworkInterface.getNetworkInterfaces()

            while (interfaces.hasMoreElements()) {
                val networkInterface =
                    interfaces.nextElement()

                if (!networkInterface.isUp ||
                    networkInterface.isLoopback
                ) {
                    continue
                }

                val addresses =
                    networkInterface.inetAddresses

                while (addresses.hasMoreElements()) {
                    val address =
                        addresses.nextElement()

                    if (
                        address is Inet4Address &&
                        !address.isLoopbackAddress &&
                        !address.isLinkLocalAddress
                    ) {
                        return address.hostAddress
                    }
                }
            }

            null
        } catch (e: Exception) {
            Log.e(
                TAG,
                "Failed to get local IPv4 address",
                e
            )

            null
        }
    }
}