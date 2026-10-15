package com.fincatto.documentofiscal.utils;

import com.fincatto.documentofiscal.DFAmbiente;
import com.fincatto.documentofiscal.DFLog;
import com.fincatto.documentofiscal.cte300.classes.CTAutorizador31;
import com.fincatto.documentofiscal.cte400.classes.CTAutorizador400;
import com.fincatto.documentofiscal.mdfe3.classes.MDFAutorizador3;
import com.fincatto.documentofiscal.nfe400.classes.NFAutorizador400;
import com.fincatto.documentofiscal.nfse.webservices.WSDANFSe;
import com.fincatto.documentofiscal.nfse.webservices.WSParametrosMunicipais;
import com.fincatto.documentofiscal.nfse.webservices.WSSefinNFSe;
import org.apache.commons.lang3.StringUtils;

import javax.net.ssl.*;
import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.security.KeyStore;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public abstract class DFCadeiaCertificados implements DFLog {

    private static final int PORT = 443;
    private static final String PROTOCOL = "TLSv1.2";
    /** Conectar e ler: sem limite de conexao o SO espera 20 s ou mais por host fora do ar. */
    private static final int TIMEOUT_MS = 10000;

    /**
     * Andamento da geracao, um aviso por servidor consultado.
     *
     * <p>Interface simples, e nao um tipo de tela: a mesma geracao roda no desktop, que mostra a
     * barra, e na API, que so registra em log.</p>
     */
    public interface Progresso {
        /**
         * @param atual  servidor que esta sendo consultado agora, a partir de 1
         * @param total  quantos servidores serao consultados
         * @param host   endereco do servidor
         */
        void consultando(int atual, int total, String host);
    }

    public static byte[] geraCadeiaCertificados(final DFAmbiente ambiente, final String senha) throws Exception {
        return geraCadeiaCertificados(ambiente, senha, null);
    }

    /**
     * Gera a cadeia consultando cada servidor da SEFAZ uma vez.
     *
     * <p>Os enderecos sao agrupados por host antes: varios servicos (NF-e e NFC-e, autorizadores que
     * compartilham a SVRS, CT-e 3.1 e 4.00) ficam no mesmo servidor, e o alias do certificado ja e o
     * host — repetir o handshake so custava tempo.</p>
     *
     * @param progresso avisado antes de cada servidor; pode ser nulo
     */
    public static byte[] geraCadeiaCertificados(final DFAmbiente ambiente, final String senha,
                                                final Progresso progresso) throws Exception {
        final KeyStore keyStore = KeyStore.getInstance(KeyStore.getDefaultType());
        keyStore.load(null, senha.toCharArray());

        final List<String> hosts = DFCadeiaCertificados.hosts(ambiente);
        for (int i = 0; i < hosts.size(); i++) {
            if (progresso != null) {
                progresso.consultando(i + 1, hosts.size(), hosts.get(i));
            }
            DFCadeiaCertificados.get(keyStore, hosts.get(i));
        }

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            // grava o keystore em um array de bytes
            keyStore.store(out, senha.toCharArray());
            return out.toByteArray();
        }
    }

    /** Servidores a consultar, sem repeticao, na ordem em que aparecem. */
    private static List<String> hosts(final DFAmbiente ambiente) {
        final List<String> urls = new ArrayList<>();
        // NFe e NFCe...
        for (final NFAutorizador400 aut : NFAutorizador400.values()) {
            urls.add(aut.getNfeStatusServico(ambiente));
            urls.add(aut.getNfceStatusServico(ambiente));
        }

        //URLs especificas do AN (www.fazenda.gov.br e www1.fazenda.gov.br)
        urls.add(NFAutorizador400.AN.getRecepcaoEventoAN(ambiente));
        urls.add(NFAutorizador400.AN.getNFeDistribuicaoDFe(ambiente));

        // MDFE
        for (final MDFAutorizador3 aut : MDFAutorizador3.values()) {
            urls.add(aut.getMDFeStatusServico(ambiente));
        }

        // CTe
        for (final CTAutorizador31 aut : CTAutorizador31.values()) {
            urls.add(aut.getCteStatusServico(ambiente));
        }

        // CTe 4.00
        for (final CTAutorizador400 aut : CTAutorizador400.values()) {
            urls.add(aut.getCteStatusServico(ambiente));
        }

        // NFSe
        urls.add(WSSefinNFSe.URL_BASE_PRODUCAO);
        urls.add(WSSefinNFSe.URL_BASE_HOMOLOGACAO);
        urls.add(WSDANFSe.URL_BASE_PRODUCAO);
        urls.add(WSDANFSe.URL_BASE_HOMOLOGACAO);
        urls.add(WSParametrosMunicipais.URL_BASE_PRODUCAO);
        urls.add(WSParametrosMunicipais.URL_BASE_HOMOLOGACAO);

        final Set<String> hosts = new LinkedHashSet<>();
        for (final String url : urls) {
            if (StringUtils.isBlank(url)) {
                continue;
            }
            try {
                final String host = new URI(url).getHost();
                if (StringUtils.isNotBlank(host)) {
                    hosts.add(host.toLowerCase());
                }
            } catch (final Exception e) {
                DFLog.getLogger(DFCadeiaCertificados.class).error(String.format("[%s] URL invalida: %s", url, e));
            }
        }
        return new ArrayList<>(hosts);
    }

    private static void get(final KeyStore keyStore, final String host) throws Exception {
        DFLog.getLogger(DFCadeiaCertificados.class).debug("Obtendo cadeia de certificados para o host: {}", host);
        final TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        //trustManagerFactory.init(keyStore);
        trustManagerFactory.init((KeyStore) null);

        final X509TrustManager defaultTrustManager = (X509TrustManager) trustManagerFactory.getTrustManagers()[0];
        final SavingTrustManager savingTrustManager = new SavingTrustManager(defaultTrustManager);

        final SSLContext sslContext = SSLContext.getInstance(DFCadeiaCertificados.PROTOCOL);
        sslContext.init(null, new TrustManager[]{savingTrustManager}, null);

        DFLog.getLogger(DFCadeiaCertificados.class).debug("Abrindo conexao para o servidor: {}:{}", host, DFCadeiaCertificados.PORT);
        // Conecta o socket simples com limite de tempo e so depois sobe o TLS por cima: assim o
        // SNI continua sendo o host (createSocket() sem endereco nao o enviaria).
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, DFCadeiaCertificados.PORT), DFCadeiaCertificados.TIMEOUT_MS);
            socket.setSoTimeout(DFCadeiaCertificados.TIMEOUT_MS);
            try (SSLSocket sslSocket = (SSLSocket) sslContext.getSocketFactory()
                    .createSocket(socket, host, DFCadeiaCertificados.PORT, true)) {
                sslSocket.startHandshake();
            }
        } catch (final Exception e) {
            DFLog.getLogger(DFCadeiaCertificados.class).error(String.format("[%s] %s", host, e.toString()));
        }

        // se conseguir obter a cadeia de certificados, adiciona no keystore
        if (savingTrustManager.chain != null) {
            DFLog.getLogger(DFCadeiaCertificados.class).debug("Certificados enviados pelo servidor: {}", savingTrustManager.chain.length);
            for (int i = 0; i < savingTrustManager.chain.length; i++) {
                final X509Certificate certificate = savingTrustManager.chain[i];
                final String alias = String.format("%s.%s", host, i + 1);
                keyStore.setCertificateEntry(alias, certificate);
                DFLog.getLogger(DFCadeiaCertificados.class).debug("Adicionado certificado no keystore com o alias: {}", alias);
            }
        }
    }

    private static class SavingTrustManager implements X509TrustManager {
        private final X509TrustManager trustManager;
        private X509Certificate[] chain;

        SavingTrustManager(final X509TrustManager trustManager) {
            this.trustManager = trustManager;
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
            return this.trustManager.getAcceptedIssuers();
        }

        @Override
        public void checkClientTrusted(final X509Certificate[] chain, final String authType) throws CertificateException {
            this.trustManager.checkClientTrusted(chain, authType);
        }

        @Override
        public void checkServerTrusted(final X509Certificate[] chain, final String authType) throws CertificateException {
            this.chain = chain;
            this.trustManager.checkServerTrusted(chain, authType);
        }
    }
}
