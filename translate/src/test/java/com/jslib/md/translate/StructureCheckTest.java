package com.jslib.md.translate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;

import org.junit.Test;

public class StructureCheckTest {
	@Test
	public void GivenSourceWithBackslashLine_WhenRepair_ThenKeepTranslation() {
		// GIVEN
		String escapedSource = "\\| escaped";
		String escapedTranslation = "\\| escaped ro";
		String plainSource = "text";
		String escapedMarkersTranslation = "  \\\\ - item\n\\# heading\n1. x\n\\ 2. y";
		String strayLinesTranslation = "- a\n\\\n- b\n / \n- c\n\\";

		// WHEN
		String keptTranslation = StructureCheck.repair(escapedSource, escapedTranslation);
		String repairedMarkers = StructureCheck.repair(plainSource, escapedMarkersTranslation);
		String repairedLines = StructureCheck.repair(plainSource, strayLinesTranslation);

		// THEN
		assertThat(keptTranslation, equalTo("\\| escaped ro"));
		assertThat(repairedMarkers, equalTo("  - item\n# heading\n1. x\n2. y"));
		assertThat(repairedLines, equalTo("- a\n- b\n- c\n"));
	}

	@Test
	public void GivenInsertedReplacementOrControlCharacters_WhenRepair_ThenRemoveCharactersNotInSource() {
		// GIVEN
		// characters model inserts inside identifiers, seen with Gemma 4 on Romanian translation
		String source = "| REQ-RET-03 | Finished work. | carried over | | ADR-0011 |\r\n| REQ-RET-04 | x | | | ADR-0012 |";
		String translation = "| REQ-RET-03 | Munca finalizată. | reportat | | ADR-0�011 |\r\n| REQ-RET-04 | x | | | ADR-0\t01\u0000\u001B2 |";
		String tabSource = "-\titem\twith tab";
		String tabTranslation = "-\telement\tcu tab�";
		String backslashSource = "\\| escaped";
		String backslashTranslation = "\\| escaped� ro";

		// WHEN
		String repaired = StructureCheck.repair(source, translation);
		String tabRepaired = StructureCheck.repair(tabSource, tabTranslation);
		String backslashRepaired = StructureCheck.repair(backslashSource, backslashTranslation);

		// THEN
		// line breaks and non ASCII letters are kept
		assertThat(repaired, equalTo("| REQ-RET-03 | Munca finalizată. | reportat | | ADR-0011 |\r\n| REQ-RET-04 | x | | | ADR-0012 |"));
		// tab is kept when source has tabs
		assertThat(tabRepaired, equalTo("-\telement\tcu tab"));
		// characters are removed even if source line prefixes disable line artifacts repair
		assertThat(backslashRepaired, equalTo("\\| escaped ro"));
	}

	@Test
	public void GivenIdentifiersWithChangedCase_WhenRepair_ThenRestoreSourceIdentifiers() {
		// GIVEN
		// seen with Gemma 4 on Romanian translation of REQ-RET-07 row
		String source = "| REQ-RET-07 | Counts and reports. | new | Q-RET-1, ADR-0011 |";
		String translation = "| req-ret-07 | Numărări și rapoarte. | nou | Q-ret-1, adr-0011 |";
		String longerSource = "See Q-RET-1, SAP IS-U and the e-mail.";
		String longerTranslation = "Vezi q-ret-10, x-q-ret-1, SAP is-u și e-MAIL.";

		// WHEN
		String repaired = StructureCheck.repair(source, translation);
		String longerRepaired = StructureCheck.repair(longerSource, longerTranslation);

		// THEN
		assertThat(repaired, equalTo("| REQ-RET-07 | Numărări și rapoarte. | nou | Q-RET-1, ADR-0011 |"));
		// longer identifiers, words containing an identifier and words without digits are not identifiers
		assertThat(longerRepaired, equalTo("Vezi q-ret-10, x-q-ret-1, SAP is-u și e-MAIL."));
	}

	@Test
	public void GivenAlteredOrDroppedIdentifiers_WhenStructureDifference_ThenDescribeMissingIdentifiers() {
		// GIVEN
		String source = "| REQ-RET-07 | Q-RET-1 | Q-RET-1, ADR-0011, 2023-09-29 |";
		String sameIdentifiers = "| REQ-RET-07 | Q-RET-1 | Q-RET-1, ADR-0011, Q-RET-9, 29.09.2023 |";
		String alteredIdentifiers = "| REQ-RET-07 | Q-rel-1 | Q-RET-1, ADR-0, 2023-09-29 |";

		// WHEN
		String sameDifference = StructureCheck.difference(source, sameIdentifiers);
		String alteredDifference = StructureCheck.difference(source, alteredIdentifiers);

		// THEN
		// identifiers added by translation are not reported, dates are not identifiers and repeated identifiers are counted
		assertThat(sameDifference, equalTo(null));
		assertThat(alteredDifference, equalTo("missing identifiers Q-RET-1, ADR-0011"));
	}

	@Test
	public void GivenAlteredLinkTargets_WhenRepair_ThenRestoreSourceTargets() {
		// GIVEN
		String source = "See [A](../03-q/10-maintainability.md) and [B](../06-arch/07-deployment.md#runtime).\n\n| [C](c.md) |";
		String altered = "Vezi [A](../03-q/10-maintainally.md) și [B](../0exe/06-arch/07-deployment.md#runtime).\n\n| [C](c.md) |";
		String reordered = "Vezi [B](../06-arch/07-deployment.md#runtime) și [A](../03-q/10-maintainally.md).\n\n| [C](c.md) |";
		String droppedLink = "Vezi A și [B](../0exe/06-arch/07-deployment.md#runtime).\n\n| [C](c.md) |";

		// WHEN
		String restored = StructureCheck.repair(source, altered);
		String restoredReordered = StructureCheck.repair(source, reordered);
		String keptDroppedLink = StructureCheck.repair(source, droppedLink);

		// THEN
		assertThat(restored, equalTo("Vezi [A](../03-q/10-maintainability.md) și [B](../06-arch/07-deployment.md#runtime).\n\n| [C](c.md) |"));
		// reordered target is kept, altered target takes the source target line lacks
		assertThat(restoredReordered, equalTo("Vezi [B](../06-arch/07-deployment.md#runtime) și [A](../03-q/10-maintainability.md).\n\n| [C](c.md) |"));
		// line with a different links count is not repaired; reported by difference instead
		assertThat(keptDroppedLink, equalTo(droppedLink));
		assertThat(StructureCheck.difference(source, keptDroppedLink), equalTo("altered link targets ../0exe/06-arch/07-deployment.md#runtime"));
	}

	@Test
	public void GivenSameAndDifferentStructure_WhenStructureDifference_ThenDescribeDifference() {
		// GIVEN
		String source = "# T\n\n| a |\n|---|\n\n- x\n  - y\n1. z";
		String sameStructure = "# t\n\n| a |\n|---|\n\n- x\n  - y\n1. z";
		String differentStructure = "# t\n\n| a |\n\n- x\n- y 1. z";
		String listSource = "- a\n- b";
		String extraLine = "- a\nLOS\n- b";

		// WHEN
		String sameDifference = StructureCheck.difference(source, sameStructure);
		String differentDifference = StructureCheck.difference(source, differentStructure);
		String extraLineDifference = StructureCheck.difference(listSource, extraLine);

		// THEN
		assertThat(sameDifference, equalTo(null));
		assertThat(differentDifference, equalTo("4 lines instead of 6, 1 table rows instead of 2, 2 list items instead of 3"));
		assertThat(extraLineDifference, equalTo("3 lines instead of 2"));
	}
}
