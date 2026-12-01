package ie.setu.expenses.core

/**
 * A prefix tree (trie) over category names.
 *
 * A category has to be typed by name at the command line, and typing
 * "groceries" in full every time is friction the user will resent. A trie
 * answers "which categories start with these letters" in time proportional to
 * the prefix rather than to the number of stored categories, which is why it is
 * used here instead of scanning a list: the completion is offered as the user
 * types, and the same structure produces the suggestion in
 * "unknown category 'groceries'; did you mean groceries?".
 *
 * The tree is keyed on [Category.name]; because [Category] normalises case and
 * whitespace, insertion and lookup cannot disagree about what the key is.
 */
class CategoryTrie {

    private class Node {
        val children: MutableMap<Char, Node> = mutableMapOf()
        var category: Category? = null
    }

    private val root = Node()

    /** Number of distinct categories stored. */
    var size: Int = 0
        private set

    fun insert(category: Category) {
        var node = root
        for (character in category.name) {
            node = node.children.getOrPut(character) { Node() }
        }
        if (node.category == null) size++
        node.category = category
    }

    fun insertAll(categories: Iterable<Category>) = categories.forEach(::insert)

    /**
     * Categories whose name starts with [prefix], in alphabetical order.
     *
     * At most [limit] are returned. Traversal visits children in sorted order,
     * so the result is already lexicographic and the first [limit] matches are
     * the alphabetically first ones - no sort of the whole set is needed.
     */
    fun complete(prefix: String, limit: Int = DEFAULT_LIMIT): List<Category> {
        require(limit > 0) { "limit must be positive" }
        var node = root
        for (character in prefix.trim().lowercase()) {
            node = node.children[character] ?: return emptyList()
        }
        val found = mutableListOf<Category>()
        collect(node, found, limit)
        return found
    }

    /** True when [category] is stored, keyed by its normalised name. */
    fun contains(category: Category): Boolean {
        var node = root
        for (character in category.name) {
            node = node.children[character] ?: return false
        }
        return node.category != null
    }

    /** The closest stored categories to [attempt], nearest first. */
    fun suggestions(attempt: String, limit: Int = DEFAULT_LIMIT): List<Category> =
        complete(attempt.trim().take(PREFIX_LENGTH), limit)

    private fun collect(node: Node, found: MutableList<Category>, limit: Int) {
        node.category?.let(found::add)
        for (character in node.children.keys.sorted()) {
            if (found.size >= limit) break
            collect(node.children.getValue(character), found, limit)
        }
    }

    companion object {
        /** Default number of completions offered. */
        const val DEFAULT_LIMIT: Int = 5

        /** Length of the prefix used when suggesting a correction. */
        const val PREFIX_LENGTH: Int = 3
    }
}
