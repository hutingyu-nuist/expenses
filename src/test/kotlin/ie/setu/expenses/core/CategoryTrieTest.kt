package ie.setu.expenses.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class CategoryTrieTest {

    private fun trieOf(vararg names: String): CategoryTrie =
        CategoryTrie().apply {
            insertAll(names.map { Category.parse(it).getOrThrow() })
        }

    @Test
    fun `returns completions in alphabetical order`() {
        val trie = trieOf("transport", "groceries", "grocer", "gym")

        val matches = trie.complete("gro")

        assertEquals(listOf("grocer", "groceries"), matches.map { it.name })
    }

    @Test
    fun `is case insensitive on the prefix`() {
        val trie = trieOf("groceries")

        assertEquals(listOf("groceries"), trie.complete("GRO").map { it.name })
    }

    @Test
    fun `ignores surrounding whitespace in the prefix`() {
        val trie = trieOf("groceries")

        assertEquals(1, trie.complete("  gro  ").size)
    }

    @Test
    fun `returns nothing for a prefix no category starts with`() {
        val trie = trieOf("groceries", "gym")

        assertTrue(trie.complete("zz").isEmpty())
    }

    @Test
    fun `stops at the requested limit`() {
        val trie = trieOf("a", "ab", "abc", "abcd", "abcde")

        assertEquals(2, trie.complete("a", limit = 2).size)
    }

    @Test
    fun `rejects a non-positive limit`() {
        val trie = trieOf("a")

        assertThrows<IllegalArgumentException> { trie.complete("a", limit = 0) }
    }

    @Test
    fun `counts a category once even when inserted repeatedly`() {
        val trie = trieOf("groceries", "groceries", "Groceries")

        assertEquals(1, trie.size)
        assertEquals(1, trie.complete("gro").size)
    }

    @Test
    fun `reports membership by normalised name`() {
        val trie = trieOf("eating out")

        assertTrue(trie.contains(Category.parse("Eating  Out").getOrThrow()))
        assertFalse(trie.contains(Category.parse("eating").getOrThrow()))
    }

    @Test
    fun `suggests the nearest stored category for a misspelling`() {
        val trie = trieOf("groceries", "gym", "transport")

        assertEquals(listOf("groceries"), trie.suggestions("grocries").map { it.name })
    }

    @Test
    fun `suggests nothing when the prefix matches nothing`() {
        val trie = trieOf("groceries")

        assertTrue(trie.suggestions("zzz").isEmpty())
    }
}
