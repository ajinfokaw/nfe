package com.fincatto.documentofiscal.nfse.webservices;

import com.fincatto.documentofiscal.DFAmbiente;
import com.fincatto.documentofiscal.DFLog;
import com.fincatto.documentofiscal.nfse.NFSeConfig;
import com.fincatto.documentofiscal.nfse.classes.nfsenacional.*;
import com.fincatto.documentofiscal.nfse.utils.NFSeDPSUtils;
import com.fincatto.documentofiscal.nfse.utils.NFSeEventoUtils;
import com.fincatto.documentofiscal.nfse.utils.NFSeHttpClient;
import com.fincatto.documentofiscal.nfse.utils.NFSeObjectMapper;
import com.fincatto.documentofiscal.utils.DFAssinaturaDigital;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class WSSefinNFSe implements DFLog {

    public static final String URL_BASE_PRODUCAO = "https://sefin.nfse.gov.br/sefinnacional";
    public static final String URL_BASE_HOMOLOGACAO = "https://sefin.producaorestrita.nfse.gov.br/sefinnacional";

    /**
     * Endereco da Sefin Nacional para o ambiente. Producao restrita e a homologacao do padrao
     * nacional: tpAmb=2 no DPS so e aceito nela, e tpAmb=1 so na producao.
     */
    public static String urlBase(final boolean producao) {
        return producao ? URL_BASE_PRODUCAO : URL_BASE_HOMOLOGACAO;
    }

    private final NFSeObjectMapper objectMapper = new NFSeObjectMapper();
    private final NFSeConfig config;


    public WSSefinNFSe(final NFSeConfig config) {
        this.config = config;
//        this.client = ;
    }

    /**
     * Consulta NFSe pela chave de acesso
     * @param nfseChaveAcesso
     * @return objeto de resposta da consulta
     * @throws Exception
     */
    public NFSeSefinNacionalGetResponse getNFSeByChaveAcesso(final String nfseChaveAcesso) throws Exception {
        return getNFSeByChaveAcesso(nfseChaveAcesso, producaoDaConfig());
    }

    /**
     * Consulta NFSe pela chave de acesso no ambiente informado (o da nota, que pode diferir do
     * ambiente da configuracao).
     */
    public NFSeSefinNacionalGetResponse getNFSeByChaveAcesso(final String nfseChaveAcesso, final boolean producao) throws Exception {
        final URI url = new URI(String.format("%s/nfse/%s", urlBase(producao), nfseChaveAcesso));
        final NFSeHttpClient.NFSeHttpResponse<String> response = new NFSeHttpClient(config).sendGetRequest(url);
        return this.objectMapper.convertValue(this.objectMapper.readTree(response.body()), NFSeSefinNacionalGetResponse.class);
    }

    /**
     * Recupera a chave de acesso da NFS-e gerada a partir de um DPS ja processado (GET /dps/{id}).
     *
     * Serve para reconciliar emissoes em que a resposta se perdeu: com o Id do DPS
     * ({@link com.fincatto.documentofiscal.nfse.utils.NFSeDPSUtils#gerarId}) descobre-se a chave e,
     * com ela, o XML da nota. Por sigilo fiscal a SEFIN so responde se o certificado da conexao for
     * de um ator da nota (prestador, tomador ou intermediario).
     *
     * @param idDps identificador do DPS (DPS + municipio + inscricao federal + serie + numero)
     * @return chave de acesso da NFS-e, ou null quando nao ha nota gerada para esse DPS
     */
    public String getChaveAcessoByIdDps(final String idDps) throws Exception {
        return getChaveAcessoByIdDps(idDps, producaoDaConfig());
    }

    /**
     * Mesmo que {@link #getChaveAcessoByIdDps(String)}, no ambiente informado.
     */
    public String getChaveAcessoByIdDps(final String idDps, final boolean producao) throws Exception {
        final URI url = new URI(String.format("%s/dps/%s", urlBase(producao), idDps));
        final NFSeHttpClient.NFSeHttpResponse<String> response = new NFSeHttpClient(config).sendGetRequest(url);
        if (response.statusCode() == 404) {
            return null;
        }
        if (response.statusCode() != 200) {
            throw new IllegalStateException(String.format("Erro ao consultar a DPS %s. HTTP %s: %s",
                    idDps, response.statusCode(), response.body()));
        }
        final com.fasterxml.jackson.databind.JsonNode raiz = this.objectMapper.readTree(response.body());
        // A API responde com a chave em "chaveAcesso"; o texto puro tambem e aceito por seguranca.
        final com.fasterxml.jackson.databind.JsonNode chave = raiz.get("chaveAcesso");
        return chave != null && !chave.isNull() ? chave.asText() : raiz.asText(null);
    }

    /**
     * Emite NFSe a partir do DPS
     */
    public NFSeSefinNacionalPostResponseSucesso emitirNFSeByDPS(final NFSeSefinNacionalDPS dps) throws Exception {
        // Gera o id e seta no objeto para preenchimento no xml
        dps.getInfDPS().setId(NFSeDPSUtils.gerarId(dps));

        byte[] gzipped;
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             java.util.zip.GZIPOutputStream gos = new java.util.zip.GZIPOutputStream(baos)) {
            gos.write(new DFAssinaturaDigital(this.config).setOmitirDeclaracaoXML(false).setUsarIdComoReferencia(false).assinarDocumento(dps.toXml()).getBytes(StandardCharsets.UTF_8));
            gos.finish();
            gzipped = baos.toByteArray();
        };

        // O endereco segue o tpAmb do proprio DPS: mandar tpAmb=1 para a producao restrita (ou o
        // contrario) e rejeicao certa.
        final boolean producao = dps.getInfDPS().getTipoAmbiente() == NFSeSefinNacionalTipoAmbiente.PRODUCAO;
        final NFSeHttpClient.NFSeHttpResponse<String> response = new NFSeHttpClient(config).sendPostRequest(new URI(String.format("%s/nfse", urlBase(producao))), String.format("{dpsXmlGZipB64:\"%s\"}", Base64.getEncoder().encodeToString(gzipped)));
        if (response.statusCode() != 201) {
            final NFSeSefinNacionalPostResponseErro responseError = this.objectMapper.convertValue(this.objectMapper.readTree(response.body()), NFSeSefinNacionalPostResponseErro.class);
            throw new IllegalStateException(String.format("Erro ao enviar DPS. Erros: %s", responseError.getErros()));
        }

        return this.objectMapper.convertValue(this.objectMapper.readTree(response.body()), NFSeSefinNacionalPostResponseSucesso.class);
    }

    /**
     * Emite um evento de cancelamento para uma NFSe
     */
    public NFSeSefinNacionalPostResponseSucesso enviarPedidoRegistroEvento(final NFSeSefinNacionalPedRegEvt pedidoRegistroEvento) throws Exception {
        // Gera o id e seta no objeto para preenchimento no xml
        pedidoRegistroEvento.getInfPedReg().setId(NFSeEventoUtils.gerarId(pedidoRegistroEvento));

        byte[] gzipped;
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             java.util.zip.GZIPOutputStream gos = new java.util.zip.GZIPOutputStream(baos)) {
            gos.write(new DFAssinaturaDigital(this.config).setOmitirDeclaracaoXML(false).setUsarIdComoReferencia(false).assinarDocumento(pedidoRegistroEvento.toXml(), "infPedReg").getBytes(StandardCharsets.UTF_8));
            gos.finish();
            gzipped = baos.toByteArray();
        }

        // Mesmo criterio do DPS: o evento vai para o ambiente do seu tpAmb.
        final boolean producao = pedidoRegistroEvento.getInfPedReg().getTpAmb() == NFSeSefinNacionalTipoAmbiente.PRODUCAO;
        final URI url = new URI(String.format("%s/nfse/%s/eventos", urlBase(producao), pedidoRegistroEvento.getInfPedReg().getChaveAcessoNFSE()));
        final NFSeHttpClient.NFSeHttpResponse<String> response = new NFSeHttpClient(config).sendPostRequest(url, String.format("{pedidoRegistroEventoXmlGZipB64:\"%s\"}", Base64.getEncoder().encodeToString(gzipped)));

        if (response.statusCode() != 201) {
            final NFSeSefinNacionalPostResponseErro responseError = this.objectMapper.convertValue(this.objectMapper.readTree(response.body()), NFSeSefinNacionalPostResponseErro.class);
            throw new IllegalStateException(String.format("Erro ao enviar pedido de registro de evento. Erros: %s", responseError.getErros()));
        }

        return this.objectMapper.convertValue(this.objectMapper.readTree(response.body()), NFSeSefinNacionalPostResponseSucesso.class);
    }

    private boolean producaoDaConfig() {
        return this.config.getAmbiente() == DFAmbiente.PRODUCAO;
    }
}
