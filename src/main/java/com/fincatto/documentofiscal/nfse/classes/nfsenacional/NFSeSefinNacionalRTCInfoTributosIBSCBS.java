package com.fincatto.documentofiscal.nfse.classes.nfsenacional;

import org.simpleframework.xml.Element;
import org.simpleframework.xml.Root;

/**
 * Tributos do grupo IBS/CBS informados na DPS ({@code trib}), conforme TCRTCInfoTributosIBSCBS.
 */
@Root(name = "trib")
public class NFSeSefinNacionalRTCInfoTributosIBSCBS {

    // NT 009: grupo opcional; opcional para ler a NFS-e nos dois leiautes.
    @Element(name = "gIBSCBS", required = false)
    protected NFSeSefinNacionalRTCInfoTributosSitClas situacaoClassificacaoTributaria;

    public NFSeSefinNacionalRTCInfoTributosSitClas getSituacaoClassificacaoTributaria() {
        return situacaoClassificacaoTributaria;
    }

    public NFSeSefinNacionalRTCInfoTributosIBSCBS setSituacaoClassificacaoTributaria(NFSeSefinNacionalRTCInfoTributosSitClas situacaoClassificacaoTributaria) {
        this.situacaoClassificacaoTributaria = situacaoClassificacaoTributaria;
        return this;
    }
}
