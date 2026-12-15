package com.fincatto.documentofiscal.cte400.classes.nota;

import com.fincatto.documentofiscal.DFBase;
import com.fincatto.documentofiscal.cte.CTeConfig;
import com.fincatto.documentofiscal.validadores.DFBigDecimalValidador;
import java.math.BigDecimal;
import org.simpleframework.xml.Element;
import org.simpleframework.xml.Namespace;
import org.simpleframework.xml.Root;

/** NT 2026.005: gTribSN/gCBSSN - alíquota efetiva (3v2-4) e valor (13v2) da CBS do Simples Nacional. */
@Root(name = "gCBSSN")
@Namespace(reference = CTeConfig.NAMESPACE)
public class CTeTTribSNCBS extends DFBase {

    private static final long serialVersionUID = 1L;

    @Element(name = "pCBSSN", required = true)
    private String pCBSSN;

    @Element(name = "vCBSSN", required = true)
    private String vCBSSN;

    public String getPCBSSN() {
        return pCBSSN;
    }

    public void setPCBSSN(BigDecimal pCBSSN) {
        this.pCBSSN = DFBigDecimalValidador.tamanho7ComAte4CasasDecimais(pCBSSN, "Alíquota efetiva da CBS do Simples Nacional");
    }

    public String getVCBSSN() {
        return vCBSSN;
    }

    public void setVCBSSN(BigDecimal vCBSSN) {
        this.vCBSSN = DFBigDecimalValidador.tamanho13Com2CasasDecimais(vCBSSN, "Valor da CBS do Simples Nacional");
    }
}
