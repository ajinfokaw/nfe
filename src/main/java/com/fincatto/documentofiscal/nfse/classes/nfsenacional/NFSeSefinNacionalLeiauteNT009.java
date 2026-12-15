package com.fincatto.documentofiscal.nfse.classes.nfsenacional;

import com.fincatto.documentofiscal.DFLog;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringReader;
import java.io.StringWriter;

/**
 * Converte o XML do DPS do leiaute vigente em produção até 06/12/2026 (XSD v1.01 de 09/02/2026)
 * para o leiaute da Nota Técnica SE/CGNFS-e 009 v1.01, Releases 1 e 2 (XSD de 24/11/2026), em uso
 * na produção restrita desde 24/11/2026 e previsto para a produção em 07/12/2026 (cronograma do
 * CGNFS-e de 25/11/2026). Leiaute errado para o ambiente = E1235 (Falha no esquema XML do DF-e).
 *
 * <p>O modelo de classes continua sendo o do leiaute vigente; a conversão é feita sobre o XML
 * serializado, antes da assinatura. Mudanças aplicadas:</p>
 * <ul>
 *     <li>{@code infDPS/finNFSe} (obrigatório): sai de {@code IBSCBS} e vai para logo depois de
 *     {@code tpEmit} (e de {@code cMotivoEmisTI}, se houver). Único valor válido: 0 (regular).</li>
 *     <li>{@code infDPS/indDest} (obrigatório, mesmo sem {@code IBSCBS}) e {@code infDPS/dest}:
 *     saem de {@code IBSCBS} e vão para depois de {@code toma} (Release 2, item 2.11). Sem valor
 *     de origem, vai 0 (o destinatário é o próprio tomador).</li>
 *     <li>{@code cServ/xDescServ}: passa para o fim do grupo (depois de {@code cNBS} e
 *     {@code cIntContrib}).</li>
 *     <li>{@code valores/vDedRed} vira {@code vAjusteBC}: {@code pDR} → {@code pAjusteBCISSQN},
 *     {@code vDR} → {@code vAjusteBCISSQN}. Dedução por documentos mudou de estrutura e não é
 *     convertida (fica no log).</li>
 *     <li>{@code IBSCBS/valores/trib}: {@code CST} e {@code cClassTrib} saem de {@code gIBSCBS} e
 *     sobem para {@code trib}; {@code gIBSCBS} vazio é removido.</li>
 * </ul>
 */
public final class NFSeSefinNacionalLeiauteNT009 implements DFLog {

    public static final String NS = "http://www.sped.fazenda.gov.br/nfse";
    private static final String FIN_NFSE_REGULAR = "0";
    private static final String IND_DEST_TOMADOR = "0";

    private NFSeSefinNacionalLeiauteNT009() {
    }

    public static String converter(final String xmlDps) throws Exception {
        return new NFSeSefinNacionalLeiauteNT009().converterXml(xmlDps);
    }

    private String converterXml(final String xmlDps) throws Exception {
        final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        final Document doc = factory.newDocumentBuilder().parse(new org.xml.sax.InputSource(new StringReader(xmlDps)));

        final Element infDPS = filho(doc.getDocumentElement(), "infDPS");
        if (infDPS == null) {
            return xmlDps;
        }
        moverFinNFSe(doc, infDPS);
        moverDestinatario(doc, infDPS);
        moverXDescServ(infDPS);
        converterDeducao(doc, infDPS);
        subirCstClassTrib(infDPS);
        return serializar(doc);
    }

    /** finNFSe: de IBSCBS para infDPS, depois de tpEmit/cMotivoEmisTI. */
    private void moverFinNFSe(final Document doc, final Element infDPS) {
        String valor = FIN_NFSE_REGULAR;
        final Element ibscbs = filho(infDPS, "IBSCBS");
        if (ibscbs != null) {
            final Element finAntigo = filho(ibscbs, "finNFSe");
            if (finAntigo != null) {
                if (!finAntigo.getTextContent().trim().isEmpty()) {
                    valor = finAntigo.getTextContent().trim();
                }
                ibscbs.removeChild(finAntigo);
            }
        }
        if (filho(infDPS, "finNFSe") != null) {
            return;
        }
        final Element fin = doc.createElementNS(NS, "finNFSe");
        fin.setTextContent(valor);
        Element ancora = filho(infDPS, "cMotivoEmisTI");
        if (ancora == null) {
            ancora = filho(infDPS, "tpEmit");
        }
        inserirDepois(infDPS, ancora, fin);
    }

    /** indDest e dest: de IBSCBS para infDPS, depois de toma (ou de prest, sem tomador). */
    private void moverDestinatario(final Document doc, final Element infDPS) {
        final Element ibscbs = filho(infDPS, "IBSCBS");
        final Element indAntigo = filho(ibscbs, "indDest");
        final Element destAntigo = filho(ibscbs, "dest");
        if (indAntigo != null) {
            ibscbs.removeChild(indAntigo);
        }
        if (destAntigo != null) {
            ibscbs.removeChild(destAntigo);
        }
        Element ind = filho(infDPS, "indDest");
        if (ind == null) {
            final String valor = indAntigo != null ? indAntigo.getTextContent().trim() : "";
            ind = texto(doc, "indDest", valor.isEmpty() ? IND_DEST_TOMADOR : valor);
            Element ancora = filho(infDPS, "toma");
            if (ancora == null) {
                ancora = filho(infDPS, "prest");
            }
            inserirDepois(infDPS, ancora, ind);
        }
        if (destAntigo != null && filho(infDPS, "dest") == null) {
            inserirDepois(infDPS, ind, destAntigo);
        }
    }

    /** xDescServ vai para o fim de cServ. */
    private void moverXDescServ(final Element infDPS) {
        final Element cServ = filho(filho(infDPS, "serv"), "cServ");
        final Element desc = filho(cServ, "xDescServ");
        if (desc != null) {
            cServ.removeChild(desc);
            cServ.appendChild(desc);
        }
    }

    /** valores/vDedRed → vAjusteBC (pDR/vDR). */
    private void converterDeducao(final Document doc, final Element infDPS) {
        final Element valores = filho(infDPS, "valores");
        final Element vDedRed = filho(valores, "vDedRed");
        if (vDedRed == null) {
            return;
        }
        final Element ajuste = doc.createElementNS(NS, "vAjusteBC");
        final Element pDR = filho(vDedRed, "pDR");
        final Element vDR = filho(vDedRed, "vDR");
        if (pDR != null) {
            ajuste.appendChild(texto(doc, "pAjusteBCISSQN", pDR.getTextContent()));
        } else if (vDR != null) {
            ajuste.appendChild(texto(doc, "vAjusteBCISSQN", vDR.getTextContent()));
        }
        if (filho(vDedRed, "documentos") != null) {
            this.getLogger().warn("DPS NT 009: deducao por documentos (vDedRed/documentos) nao convertida para vAjusteBC/documentos");
        }
        valores.replaceChild(ajuste, vDedRed);
    }

    /** IBSCBS/valores/trib: CST e cClassTrib saem de gIBSCBS para trib. */
    private void subirCstClassTrib(final Element infDPS) {
        final Element trib = filho(filho(filho(infDPS, "IBSCBS"), "valores"), "trib");
        final Element g = filho(trib, "gIBSCBS");
        if (g == null) {
            return;
        }
        final Element cst = filho(g, "CST");
        final Element cClassTrib = filho(g, "cClassTrib");
        if (cst != null) {
            g.removeChild(cst);
            trib.insertBefore(cst, g);
        }
        if (cClassTrib != null) {
            g.removeChild(cClassTrib);
            trib.insertBefore(cClassTrib, g);
        }
        if (filho(g, null) == null) {
            trib.removeChild(g);
        }
    }

    // ---- utilitários DOM ----

    /** Primeiro filho elemento com o nome local informado (null = qualquer elemento). */
    private static Element filho(final Element pai, final String nomeLocal) {
        if (pai == null) {
            return null;
        }
        for (Node n = pai.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n.getNodeType() == Node.ELEMENT_NODE
                    && (nomeLocal == null || nomeLocal.equals(n.getLocalName()))) {
                return (Element) n;
            }
        }
        return null;
    }

    private static void inserirDepois(final Element pai, final Element ancora, final Element novo) {
        if (ancora == null) {
            pai.insertBefore(novo, pai.getFirstChild());
            return;
        }
        Node proximo = ancora.getNextSibling();
        if (proximo == null) {
            pai.appendChild(novo);
        } else {
            pai.insertBefore(novo, proximo);
        }
    }

    private static Element texto(final Document doc, final String nome, final String valor) {
        final Element e = doc.createElementNS(NS, nome);
        e.setTextContent(valor == null ? "" : valor.trim());
        return e;
    }

    private static String serializar(final Document doc) throws Exception {
        final Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.INDENT, "no");
        final StringWriter writer = new StringWriter();
        transformer.transform(new DOMSource(doc), new StreamResult(writer));
        return writer.toString();
    }
}
