package com.jslib.md.translate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;

import java.util.List;

import org.junit.Test;

import com.jslib.md.translate.Chunks.Chunk;

public class ChunksTest {
	@Test
	public void GivenLfAndCrlfParagraphs_WhenChunks_ThenSplitOnBlankLines() {
		// GIVEN
		String lfText = "one\ntwo\n\nthree\n";
		String crlfText = "one\r\n\r\n\r\ntwo\r\n \r\nthree";

		// WHEN
		List<String> lfChunks = texts(Chunks.split(lfText, "\n\n", 7));
		List<String> crlfChunks = texts(Chunks.split(crlfText, "\r\n\r\n", 3));

		// THEN
		assertThat(lfChunks, contains("one\ntwo", "three"));
		assertThat(crlfChunks, contains("one", "two", "three"));
	}

	@Test
	public void GivenCrlfTableRows_WhenChunks_ThenKeepRowsInSameParagraph() {
		// GIVEN
		String tableWithHeaderSeparator = "| a |\r\n|---|\r\n| b |\r\n\r\npara";
		String tableWithoutHeaderSeparator = "| a |\r\n| b |\r\n\r\npara";

		// WHEN
		List<String> longChunks = texts(Chunks.split(tableWithHeaderSeparator, "\r\n\r\n", 3000));
		List<String> shortChunks = texts(Chunks.split(tableWithoutHeaderSeparator, "\r\n\r\n", 12));

		// THEN
		assertThat(longChunks, contains("| a |\r\n|---|\r\n| b |\r\n\r\npara"));
		assertThat(shortChunks, contains("| a |\r\n| b |", "para"));
	}

	@Test
	public void GivenShortParagraphs_WhenChunks_ThenGroupUpToChunkLength() {
		// GIVEN
		String fourParagraphs = "aa\n\nbb\n\ncc\n\ndd";
		String twoParagraphs = "aa\n\nbb";

		// WHEN
		List<String> smallChunks = texts(Chunks.split(fourParagraphs, "\n\n", 6));
		List<String> largeChunks = texts(Chunks.split(twoParagraphs, "\n\n", 3000));

		// THEN
		assertThat(smallChunks, contains("aa\n\nbb", "cc\n\ndd"));
		assertThat(largeChunks, hasSize(1));
	}

	@Test
	public void GivenParagraphOverflowingChunk_WhenChunks_ThenStartNewChunk() {
		// GIVEN
		String text = "aaaa\n\nbbbbbbbb\n\ncc";

		// WHEN
		List<Chunk> chunks = Chunks.split(text, "\n\n", 10);

		// THEN
		assertThat(texts(chunks), contains("aaaa", "bbbbbbbb", "cc"));
		assertThat(chunks.stream().map(chunk -> chunk.text().length()).toList(), everyItem(lessThanOrEqualTo(10)));
	}

	@Test
	public void GivenParagraphLongerThanChunk_WhenChunks_ThenSplitAtLinesAsContinuation() {
		// GIVEN
		String text = "intro\r\n\r\n| a |\r\n|---|\r\n| b |\r\n| c |\r\n\r\nend";

		// WHEN
		List<Chunk> chunks = Chunks.split(text, "\r\n\r\n", 13);

		// THEN
		assertThat(chunks, contains( //
				new Chunk("intro", false), //
				new Chunk("| a |\r\n|---|", false), //
				new Chunk("| b |\r\n| c |", true), //
				new Chunk("end", false)));
	}

	@Test
	public void GivenLineLongerThanChunk_WhenChunks_ThenKeepLineWhole() {
		// GIVEN
		String text = "aaaaaaaaaa\nb\nc";

		// WHEN
		List<Chunk> chunks = Chunks.split(text, "\n\n", 5);

		// THEN
		assertThat(chunks, contains(new Chunk("aaaaaaaaaa", false), new Chunk("b\nc", true)));
	}

	private static List<String> texts(List<Chunk> chunks) {
		return chunks.stream().map(Chunk::text).toList();
	}
}
