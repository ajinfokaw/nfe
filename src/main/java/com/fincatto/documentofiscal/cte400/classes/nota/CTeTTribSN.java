package com.fincatto.documentofiscal.cte400.classes.nota;

import com.fincatto.documentofiscal.DFBase;
import com.fincatto.documentofiscal.cte.CTeConfig;
import org.simpleframework.xml.Element;
import org.simpleframework.xml.Namespace;
import org.simpleframework.xml.Root;

/**
 * NT 2026.005 (CT-e - Simples Nacional): grupo gTribSN de imp/IBSCBS, com a composição do IBS e da CBS
 * do optante do Simples Nacional.
 *
 * <p>Optante sem regime regular (CRT 1): gIBSSN e gCBSSN obrigatórios (rej. 1101) e sem gIBSCBS (rej. 1100).
 * Excesso de sublimite sem regime regular (CRT 2): só gCBSSN (rej. 1103/1104). Regime regular: não informar
 * (rej. 1102).</p>
 */
@Root(name = "gTribSN")
@Namespace(reference = CTeConfig.NAMESPACE)
public class CTeTTribSN extends DFBase {

    private static final long serialVersionUID = 1L;

    @Element(name = "gIBSSN", required = false)
    private CTeTTribSNIBS gIBSSN;

    @Element(name = "gCBSSN", required = false)
    private CTeTTribSNCBS gCBSSN;

    public CTeTTribSNIBS getGIBSSN() {
        return gIBSSN;
    }

    public void setGIBSSN(CTeTTribSNIBS gIBSSN) {
        this.gIBSSN = gIBSSN;
    }

    public CTeTTribSNCBS getGCBSSN() {
        return gCBSSN;
    }

    public void setGCBSSN(CTeTTribSNCBS gCBSSN) {
        this.gCBSSN = gCBSSN;
    }
}
