<!--
Use when: writing a paper, article, thesis chapter or research report for a scholarly audience.
Value: a familiar, sober layout with the abstract up front, so that reviewers grasp the contribution first.
Structure: Serif, justified text with a centered title block and an abstract from document.abstract.
-->

# Introduction

Backup stores keep many similar versions of the same files. Deduplication stores identical chunks once, so its
efficiency depends on how files are split into chunks [1].

# Method

We sampled 120 installations and recorded, every week, the logical and physical size of each store.

## Chunking strategies

| Strategy        | Mean chunk size | Ratio |
|-----------------|----------------:|------:|
| Fixed blocks    |           64 KB |  3.2  |
| Content defined |           64 KB |  4.2  |

# Results

Content defined chunking saved 31% more space; the throughput cost was 6% on average.

> Space savings grew with store age, since older stores hold more versions of each file.

# References

1. A. Author, *Content defined chunking revisited*, Journal of Storage, 2024.
