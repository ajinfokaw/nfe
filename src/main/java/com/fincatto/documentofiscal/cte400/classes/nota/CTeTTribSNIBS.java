package com.fincatto.documentofiscal.cte400.classes.nota;

import com.fincatto.documentofiscal.DFBase;
import com.fincatto.documentofiscal.cte.CTeConfig;
import com.fincatto.documentofiscal.validadores.DFBigDecimalValidador;
import java.math.BigDecimal;
import org.simpleframework.xml.Element;
import org.simpleframework.xml.Namespace;
import org.simpleframework.xml.Root;

/** NT 2026.005: gTribSN/gIBSSN - alíquota efetiva (3v2-4) e valor (13v2) do IBS do Simples Nacional. */
@Root(name = "gIBSSN")
@Namespace(reference = CTeConfig.NAMESPACE)
public class CTeTTribSNIBS extends DFBase {

    private static final long serialVersionUID = 1L;

    @Element(name = "pIBSSN", required = true)
    private String pIBSSN;

    @Element(name = "vIBSSN", required = true)
    private String vIBSSN;

    public String getPIBSSN() {
        return pIBSSN;
    }

    public void setPIBSSN(BigDecimal pIBSSN) {
        this.pIBSSN = DFBigDecimalValidador.tamanho7ComAte4CasasDecimais(pIBSSN, "Alíquota efetiva do IBS do Simples Nacional");
    }

    public String getVIBSSN() {
        return vIBSSN;
    }

    public void setVIBSSN(BigDecimal vIBSSN) {
        this.vIBSSN = DFBigDecimalValidador.tamanho13Com2CasasDecimais(vIBSSN, "Valor do IBS do Simples Nacional");
    }
}
