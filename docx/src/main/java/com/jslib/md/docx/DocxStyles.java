package com.jslib.md.docx;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import com.jslib.md.docx.xml.DocxDocument;
import com.jslib.md.docx.xml.Wml;

/**
 * Styles used by generated content, resolved against document template styles. Generated content refers to styles by
 * canonical IDs, e.g. {@link #LIST_PARAGRAPH}, while document uses template style IDs; see {@link #id(String)}. A
 * canonical style is resolved, in order, to:
 * <ol>
 * <li>template style with canonical ID,
 * <li>template style with the same built-in name, e.g. <code>heading 1</code>; Word localizes style IDs, e.g. Romanian
 * <code>Titlu1</code>, but keeps built-in style names in English,
 * <li>style definition from resources, added to document styles.
 * </ol>
 * Quote character style is resolved first from the style linked by quote paragraph style, since linked character styles
 * are custom styles with localized names.
 */
public final class DocxStyles {
	private static final Logger log = LoggerFactory.getLogger(DocxStyles.class);

	public static final String NO_SPACING = "NoSpacing";
	public static final String LIST_PARAGRAPH = "ListParagraph";
	public static final String HYPERLINK = "Hyperlink";
	public static final String TABLE = "LightShading-Accent1";
	public static final String QUOTE = "Quote";
	public static final String QUOTE_CHAR = "QuoteChar";
	public static final String INTENSE_QUOTE = "IntenseQuote";

	/** Style definition: canonical ID, style type, built-in style name and resource with style definition. */
	private record Definition(String id, String type, String name, String resource) {
	}

	/** Style definitions, in installation order; quote style must precede quote character style. */
	private static final List<Definition> DEFINITIONS = List.of( //
			new Definition("Heading1", "paragraph", "heading 1", "/heading1-style.xml"), //
			new Definition("Heading2", "paragraph", "heading 2", "/heading2-style.xml"), //
			new Definition("Heading3", "paragraph", "heading 3", "/heading3-style.xml"), //
			new Definition("Heading4", "paragraph", "heading 4", "/heading4-style.xml"), //
			new Definition("Heading5", "paragraph", "heading 5", "/heading5-style.xml"), //
			new Definition("Heading6", "paragraph", "heading 6", "/heading6-style.xml"), //
			new Definition(NO_SPACING, "paragraph", "No Spacing", "/no-spacing-style.xml"), //
			new Definition(LIST_PARAGRAPH, "paragraph", "List Paragraph", "/list-paragraph-style.xml"), //
			new Definition(HYPERLINK, "character", "Hyperlink", "/hyperlink-style.xml"), //
			new Definition(TABLE, "table", "Light Shading Accent 1", "/table-style.xml"), //
			new Definition(QUOTE, "paragraph", "Quote", "/quote-style.xml"), //
			new Definition(QUOTE_CHAR, "character", "Quote Char", "/quote-style.xml"), //
			new Definition(INTENSE_QUOTE, "paragraph", "Intense Quote", "/intense-quote-style.xml"));

	/**
	 * Resolve styles used by generated content against document styles, adding definitions of styles missing from
	 * document.
	 */
	public static DocxStyles install(DocxDocument document) throws IOException {
		Element styles = document.styles().getDocumentElement();
		Map<String, Element> stylesById = new HashMap<>();
		Map<String, Element> stylesByName = new HashMap<>();
		for (Element style : Wml.children(styles, "style")) {
			stylesById.putIfAbsent(Wml.attr(style, "styleId"), style);
			Element name = Wml.child(style, "name");
			if (name != null) {
				stylesByName.putIfAbsent(nameKey(Wml.attr(style, "type"), Wml.attr(name, "val")), style);
			}
		}

		Map<String, String> ids = new HashMap<>();
		for (Definition definition : DEFINITIONS) {
			String id = resolve(definition, stylesById, stylesByName, ids);
			if (id == null) {
				addStyle(styles, definition, stylesById);
				id = definition.id;
				log.debug("Add style {} to document.", id);
			} else if (!id.equals(definition.id)) {
				log.debug("Use template style {} for {}.", id, definition.id);
			}
			ids.put(definition.id, id);
		}
		String heading1 = ids.get("Heading1");
		return new DocxStyles(ids, pageBreakBefore(stylesById, heading1), !numberingOff(stylesById, heading1));
	}

	/**
	 * Paragraph style, or a style it is based on, is explicitly unnumbered, with numbering instance 0, e.g.
	 * <code>&lt;w:numPr&gt;&lt;w:numId w:val="0"/&gt;&lt;/w:numPr&gt;</code>, as Word writes for a style with numbering
	 * removed. A style without numbering properties is not explicitly unnumbered.
	 */
	private static boolean numberingOff(Map<String, Element> stylesById, String id) {
		Set<String> visited = new HashSet<>();
		for (Element style = stylesById.get(id); style != null && visited.add(Wml.attr(style, "styleId"));) {
			Element pPr = Wml.child(style, "pPr");
			Element numPr = pPr != null ? Wml.child(pPr, "numPr") : null;
			Element numId = numPr != null ? Wml.child(numPr, "numId") : null;
			if (numId != null) {
				return "0".equals(Wml.attr(numId, "val"));
			}
			Element basedOn = Wml.child(style, "basedOn");
			style = basedOn != null ? stylesById.get(Wml.attr(basedOn, "val")) : null;
		}
		return false;
	}

	/**
	 * Paragraph style, or a style it is based on, has page break before property, e.g. <code>&lt;w:pageBreakBefore/&gt;</code>;
	 * property value <code>0</code>, <code>false</code> or <code>off</code> disables page break inherited from base
	 * style.
	 */
	private static boolean pageBreakBefore(Map<String, Element> stylesById, String id) {
		Set<String> visited = new HashSet<>();
		for (Element style = stylesById.get(id); style != null && visited.add(Wml.attr(style, "styleId"));) {
			Element pPr = Wml.child(style, "pPr");
			Element pageBreakBefore = pPr != null ? Wml.child(pPr, "pageBreakBefore") : null;
			if (pageBreakBefore != null) {
				String value = Wml.attr(pageBreakBefore, "val");
				return value == null || value.isEmpty() || !Set.of("0", "false", "off").contains(value);
			}
			Element basedOn = Wml.child(style, "basedOn");
			style = basedOn != null ? stylesById.get(Wml.attr(basedOn, "val")) : null;
		}
		return false;
	}

	/** Template style ID for style definition or null if template does not define the style. */
	private static String resolve(Definition definition, Map<String, Element> stylesById, Map<String, Element> stylesByName, Map<String, String> ids) {
		if (stylesById.containsKey(definition.id)) {
			return definition.id;
		}
		if (definition.id.equals(QUOTE_CHAR)) {
			Element link = Wml.child(stylesById.get(ids.get(QUOTE)), "link");
			if (link != null && stylesById.containsKey(Wml.attr(link, "val"))) {
				return Wml.attr(link, "val");
			}
		}
		Element style = stylesByName.get(nameKey(definition.type, definition.name));
		return style != null ? Wml.attr(style, "styleId") : null;
	}

	/** Style name lookup key; style names are case insensitive, e.g. built-in <code>heading 1</code> and custom <code>Heading 1</code>. */
	private static String nameKey(String type, String name) {
		return type + ':' + name.toLowerCase(Locale.ROOT);
	}

	/**
	 * Add style with definition ID from definition resource, either a single style or a styles element, together with
	 * its linked style from the same resource, if missing from document, e.g. quote paragraph style and its linked
	 * character style. Added styles are registered by ID.
	 */
	private static void addStyle(Element styles, Definition definition, Map<String, Element> stylesById) throws IOException {
		Document resource;
		try (InputStream stream = DocxStyles.class.getResourceAsStream(definition.resource)) {
			if (stream == null) {
				throw new IOException("Missing style resource " + definition.resource);
			}
			resource = Wml.parse(stream);
		}
		Element root = resource.getDocumentElement();
		Wml.stripWhitespace(root);
		Map<String, Element> resourceStyles = new HashMap<>();
		for (Element style : Wml.is(root, "style") ? List.of(root) : Wml.children(root, "style")) {
			resourceStyles.put(Wml.attr(style, "styleId"), style);
		}
		Element style = resourceStyles.get(definition.id);
		if (style == null) {
			throw new IOException("Missing style " + definition.id + " from resource " + definition.resource);
		}
		stylesById.put(definition.id, (Element) styles.appendChild(styles.getOwnerDocument().importNode(style, true)));
		Element link = Wml.child(style, "link");
		if (link != null) {
			String linkId = Wml.attr(link, "val");
			Element linked = resourceStyles.get(linkId);
			if (linked != null && !stylesById.containsKey(linkId)) {
				stylesById.put(linkId, (Element) styles.appendChild(styles.getOwnerDocument().importNode(linked, true)));
			}
		}
	}

	/** Document style IDs by canonical style ID. */
	private final Map<String, String> ids;

	/** Top level heading style has page break before property, so every top level heading starts on a new page. */
	private final boolean headingPageBreak;

	/** Headings are numbered, unless template heading 1 style is explicitly unnumbered. */
	private final boolean headingNumbers;

	private DocxStyles(Map<String, String> ids, boolean headingPageBreak, boolean headingNumbers) {
		this.ids = ids;
		this.headingPageBreak = headingPageBreak;
		this.headingNumbers = headingNumbers;
	}

	/** Top level heading style starts a new page, from template heading 1 style <i>Page break before</i> option. */
	public boolean headingPageBreak() {
		return headingPageBreak;
	}

	/**
	 * Headings are numbered, 1, 1.1 and so on; template heading 1 style with numbering instance 0, Word's explicit no
	 * numbering, turns numbers off for all heading levels, e.g. for a CV.
	 */
	public boolean headingNumbers() {
		return headingNumbers;
	}

	/** Document style ID for canonical style ID, e.g. <code>Titlu1</code> for <code>Heading1</code>. */
	public String id(String canonicalId) {
		String id = ids.get(canonicalId);
		if (id == null) {
			throw new IllegalArgumentException("Unknown style " + canonicalId);
		}
		return id;
	}

	/** Document paragraph style ID for heading level, 1 to 6. */
	public String heading(int level) {
		if (level < 1 || level > 6) {
			throw new IllegalStateException("Unsupported heading level " + level);
		}
		return id("Heading" + level);
	}
}
