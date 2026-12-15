package com.fincatto.documentofiscal.nfse.webservices;

import com.fincatto.documentofiscal.DFAmbiente;
import com.fincatto.documentofiscal.DFLog;
import com.fincatto.documentofiscal.nfse.NFSeConfig;
import com.fincatto.documentofiscal.nfse.utils.NFSeHttpClient;

import java.net.URI;

public class WSDANFSe implements DFLog {

    public static final String URL_BASE_PRODUCAO = "https://adn.nfse.gov.br/";
    public static final String URL_BASE_HOMOLOGACAO = "https://adn.producaorestrita.nfse.gov.br/";
    private final NFSeConfig config;

    public WSDANFSe(final NFSeConfig config) {
        this.config = config;
    }

    /**
     * Faz o download do DANFSe em PDF utilizando a chave de acesso da NFSe.
     *
     * @param nfseChaveAcesso Chave de acesso da NFSe com 50 dígitos.
     * @return Array de bytes representando o arquivo PDF do DANFSe.
     * @throws Exception Se ocorrer um erro durante a requisição ou no processamento da resposta.
     */
    public byte[] downloadDANFSePdfByChaveAcesso(final String nfseChaveAcesso) throws Exception {
        return downloadDANFSePdfByChaveAcesso(nfseChaveAcesso, this.config.getAmbiente() == DFAmbiente.PRODUCAO);
    }

    /**
     * DANFSe no ADN do ambiente informado. Antes ia sempre para a producao, e a nota de producao
     * restrita nao era achada.
     */
    public byte[] downloadDANFSePdfByChaveAcesso(final String nfseChaveAcesso, final boolean producao) throws Exception {
        final URI url = new URI(String.format("%sdanfse/%s", producao ? URL_BASE_PRODUCAO : URL_BASE_HOMOLOGACAO, nfseChaveAcesso));
        final NFSeHttpClient.NFSeHttpResponse<byte[]> response = new NFSeHttpClient(this.config).sendGetRequestBytes(url);
        return response.body();
    }
}
