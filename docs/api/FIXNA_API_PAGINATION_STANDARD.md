# Fixna API Pagination Standard (Phase B Proposal)

> **Status:** PROPOSED — documents the three shapes in the wild (verified,
> audit §7.5) and the Phase E convergence target. No shape changes without a
> frontend-migration audit (frontends already parse both `items` and
> `content`).

## 1. Request convention (target)

```text
?page=0&size=20&sort=createdAt,desc
```

Validate page numbers (≥ 0), cap `size` (existing clamps ~50 WA/IA, ≤100
leads — keep), whitelist sort fields per endpoint (never pass client sort
strings through unsanitised). Tenant scoping always server-side.

## 2. Response shapes in the wild today

| Shape | Fields | Used by |
|---|---|---|
| (a) `items` | `{items,page,size,totalElements,totalPages}` | localboost leads/audit, consulting `PageResponse`, IA extraction search |
| (b) Spring `content` | `{content,page,size,totalElements,totalPages}` | IA documents/extractions list — **`content` vs `items` inconsistency** |
| (c) Unpaginated `List<…>` | plain array | most consulting/localboost/WA lists (bounded by tenant + filters in practice) |

## 3. Known bug (Phase E fix, with tests)

IA `InvoiceDocumentService.list()` **ignores `Pageable`**, loads all tenant
rows, hardcodes `totalPages=1` — while its extraction *search* paginates
correctly. Fix before standardising the shape.

## 4. Convergence target (Phase E, gated on frontend audit)

One shape — recommend (a) `items` (consulting + localboost majority; IA
frontends' zod schemas tolerate both) — with `page/size/totalElements/
totalPages` metadata. Small bounded collections (services catalogue, product
registry, testimonials) stay unpaginated Lists — do not force pagination.
Phase D documents per-endpoint truth; Phase E migrates shape (b) → (a) and
fixes §3. `sort` support is documented only where implemented.
