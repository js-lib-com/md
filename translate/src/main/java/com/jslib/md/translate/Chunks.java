package com.jslib.md.translate;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Split text into chunks of whole paragraphs, small enough to be translated by a single completion request. */
final class Chunks {
	/** Maximum chunk length, in characters, that keeps translation under completion tokens limit; deduced empirically. */
	static final int CHUNK_LENGTH = 3000;

	/**
	 * Blank lines, possibly with white spaces, between paragraphs, whatever line separator. Line breaks are atomic since
	 * otherwise backtracking matches CRLF as two line breaks, that is, as a blank line.
	 */
	private static final Pattern PARAGRAPHS_SEPARATOR = Pattern.compile("(?>\\R)(?:[ \\t]*(?>\\R))+");
	private static final Pattern LINE_SEPARATOR = Pattern.compile("\\R");

	/**
	 * Chunk text and how it joins previous chunk: with a line separator if it continues a paragraph split because too
	 * long, e.g. a large table, otherwise with a paragraphs separator.
	 */
	record Chunk(String text, boolean continuation) {
	}

	private Chunks() {
	}

	/**
	 * Group paragraphs into chunks not longer than given length. A paragraph longer than chunk length is split at line
	 * boundaries into continuation chunks; a single line is never split, even if longer than chunk length.
	 */
	static List<Chunk> split(String text, String paragraphsSeparator, int chunkLength) {
		List<Chunk> chunks = new ArrayList<>();
		StringBuilder chunk = new StringBuilder();
		for (String paragraph : PARAGRAPHS_SEPARATOR.split(text)) {
			if (paragraph.isBlank()) {
				continue;
			}
			paragraph = paragraph.strip();

			if (chunk.length() > 0 && chunk.length() + paragraphsSeparator.length() + paragraph.length() > chunkLength) {
				chunks.add(new Chunk(chunk.toString(), false));
				chunk.setLength(0);
			}
			if (paragraph.length() > chunkLength) {
				List<String> pieces = lines(paragraph, chunkLength);
				for (int i = 0; i < pieces.size(); ++i) {
					chunks.add(new Chunk(pieces.get(i), i > 0));
				}
				continue;
			}

			if (chunk.length() > 0) {
				chunk.append(paragraphsSeparator);
			}
			chunk.append(paragraph);
		}
		if (chunk.length() > 0) {
			chunks.add(new Chunk(chunk.toString(), false));
		}
		return chunks;
	}

	/** Split paragraph at line boundaries into pieces not longer than given length, unless a single line is longer. */
	private static List<String> lines(String paragraph, int chunkLength) {
		List<String> pieces = new ArrayList<>();
		int pieceStart = 0;
		// end of last line that still fits current piece
		int pieceEnd = -1;
		Matcher matcher = LINE_SEPARATOR.matcher(paragraph);
		while (true) {
			boolean found = matcher.find();
			int lineEnd = found ? matcher.start() : paragraph.length();
			if (pieceEnd >= 0 && lineEnd - pieceStart > chunkLength) {
				pieces.add(paragraph.substring(pieceStart, pieceEnd));
				pieceStart = nextLineStart(paragraph, pieceEnd);
			}
			pieceEnd = lineEnd;
			if (!found) {
				break;
			}
		}
		pieces.add(paragraph.substring(pieceStart));
		return pieces;
	}

	private static int nextLineStart(String paragraph, int lineEnd) {
		Matcher matcher = LINE_SEPARATOR.matcher(paragraph);
		matcher.find(lineEnd);
		return matcher.end();
	}
}
