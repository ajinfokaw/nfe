package com.fincatto.documentofiscal.nfse.classes.nfsenacional;

import com.fincatto.documentofiscal.utils.DFPersister;
import org.simpleframework.xml.*;
import org.simpleframework.xml.core.Persister;
import java.io.StringWriter;

@Namespace(reference = "http://www.sped.fazenda.gov.br/nfse")
@Root(name = "DPS")
public class NFSeSefinNacionalDPS {

    @Element(name = "infDPS")
    protected NFSeSefinNacionalInfDPS infDPS;
    @Attribute(name = "versao", empty = "1.01")
    protected String versao;
    @Element(name = "Signature", required = false)
    protected SignatureType signature;

    /**
     * Gera o XML no leiaute da NT SE/CGNFS-e 009 (XSD v1.01 de 20/10/2026): exigido na produção
     * restrita desde 20/10/2026 e na produção a partir de 01/12/2026. Desligado = leiaute anterior
     * (XSD v1.01 de 09/02/2026). Não é serializado (sem anotação Simple XML).
     */
    private transient boolean leiauteNT009;

    public boolean isLeiauteNT009() {
        return leiauteNT009;
    }

    public NFSeSefinNacionalDPS setLeiauteNT009(final boolean leiauteNT009) {
        this.leiauteNT009 = leiauteNT009;
        return this;
    }

    public NFSeSefinNacionalInfDPS getInfDPS() {
        return infDPS;
    }

    public NFSeSefinNacionalDPS setInfDPS(NFSeSefinNacionalInfDPS value) {
        this.infDPS = value;
        return this;
    }

    public String getVersao() {
        return versao;
    }

    public NFSeSefinNacionalDPS setVersao(String value) {
        this.versao = value;
        return this;
    }

    public SignatureType getSignature() {
        return signature;
    }

    public NFSeSefinNacionalDPS setSignature(SignatureType signature) {
        this.signature = signature;
        return this;
    }

    public String toXml() throws Exception {
        Persister serializer = new DFPersister();
        StringWriter writer = new StringWriter();
        serializer.write(this, writer);
        final String xml = writer.toString();
        return leiauteNT009 ? NFSeSefinNacionalLeiauteNT009.converter(xml) : xml;
    }

}
