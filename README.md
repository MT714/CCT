# Compressed Cover Tree

[**Read the report (PDF)**](report/main.pdf)

*Overview and Metric Analysis of the Compressed Cover Tree* by Marco Tessari and Andrea Pietracaprina presents a formulation of the compressed cover tree for exact nearest-neighbor and $k$-nearest-neighbor search in metric spaces.

The report defines the tree’s consistency, covering, and separation invariants and shows how they give a linear-space representation. It describes construction through single-descent insertion, gives separate search algorithms for one nearest neighbor and for general $k$, and proves their correctness. The complexity analysis uses the ambient space’s doubling dimension and doubling capacity, the reference set’s aspect ratio, and bounds involving the expansion constant.

The [LaTeX source](report/main.tex) and [bibliography](report/bibliography.bib) accompany the report. The [Java implementation](java/src/) is included for reference.
