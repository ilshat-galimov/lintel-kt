// Thin parser bridge: scalars and flat arrays only. All analysis lives in Blood.
#include <stdint.h>
#include <stddef.h>
#include <stdlib.h>
#include <string.h>
#include "tree_sitter/api.h"
extern const TSLanguage *tree_sitter_kotlin(void);

// Node record, 8 x u32, preorder:
// 0 kind | 1 start byte | 2 end byte | 3 start row | 4 end row | 5 parent index | 6 index after subtree | 7 flags
// flags: 1 named, 2 leaf, 4 error, 8 missing, 16 extra
enum { W = 8, NONE = 0xffffffffu };
typedef struct { uint32_t *v; uint64_t n, cap; } Buf;
static __thread TSParser *g_parser;
static __thread Buf g_buf;

int64_t ktp_parse(const uint8_t *src, size_t len) { // -> node count, or negative on failure
  if (!g_parser) {
    g_parser = ts_parser_new();
    if (!ts_parser_set_language(g_parser, tree_sitter_kotlin())) return -1;
  }
  TSTree *t = ts_parser_parse_string(g_parser, NULL, (const char *)src, (uint32_t)len);
  if (!t) return -2;
  g_buf.n = 0;
  TSTreeCursor c = ts_tree_cursor_new(ts_tree_root_node(t));
  uint32_t parent = NONE;
  for (;;) {
    TSNode x = ts_tree_cursor_current_node(&c);
    if (g_buf.n == g_buf.cap) {
      g_buf.cap = g_buf.cap ? g_buf.cap * 2 : 65536;
      g_buf.v = realloc(g_buf.v, g_buf.cap * W * 4);
      if (!g_buf.v) return -3;
    }
    uint32_t i = (uint32_t)g_buf.n++;
    uint32_t *r = g_buf.v + (uint64_t)i * W;
    r[0] = ts_node_symbol(x);
    r[1] = ts_node_start_byte(x); r[2] = ts_node_end_byte(x);
    r[3] = ts_node_start_point(x).row; r[4] = ts_node_end_point(x).row;
    r[5] = parent; r[6] = i + 1;
    r[7] = (ts_node_is_named(x) ? 1 : 0) | (ts_node_child_count(x) == 0 ? 2 : 0) |
           (ts_node_is_error(x) ? 4 : 0) | (ts_node_is_missing(x) ? 8 : 0) | (ts_node_is_extra(x) ? 16 : 0);
    if (ts_tree_cursor_goto_first_child(&c)) { parent = i; continue; }
    uint32_t cur = i;
    int done = 0;
    while (!ts_tree_cursor_goto_next_sibling(&c)) {
      if (!ts_tree_cursor_goto_parent(&c)) { done = 1; break; }
      cur = g_buf.v[(uint64_t)cur * W + 5];
      g_buf.v[(uint64_t)cur * W + 6] = (uint32_t)g_buf.n;
      parent = g_buf.v[(uint64_t)cur * W + 5];
    }
    if (done) break;
  }
  ts_tree_cursor_delete(&c);
  ts_tree_delete(t);
  return (int64_t)g_buf.n;
}
// Copies the last parse of this thread. out_len counts u32 values.
int32_t ktp_copy(uint32_t *out, size_t out_len) {
  if (out_len < g_buf.n * W) return -1;
  memcpy(out, g_buf.v, g_buf.n * W * 4);
  return 0;
}
// First symbol id with this name; names can repeat, so callers should compare via ktp_kind_name too.
uint32_t ktp_symbol_count(void) { return ts_language_symbol_count(tree_sitter_kotlin()); }
int32_t ktp_symbol_name(uint32_t id, uint8_t *out, size_t cap) {
  const char *s = ts_language_symbol_name(tree_sitter_kotlin(), (TSSymbol)id);
  if (!s) return -1;
  size_t n = strlen(s);
  if (n > cap) return -1;
  memcpy(out, s, n);
  return (int32_t)n;
}
