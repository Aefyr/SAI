package com.aefyr.sai.adapters.selection

/**
 * Designed to be stored within a ViewModel
 */
class SimpleKeyStorage<Key> : Selection.KeyStorage<Key> {

    private val mKeys: HashSet<Key> = HashSet()

    override fun store(key: Key) {
        mKeys.add(key)
    }

    override fun remove(key: Key) {
        mKeys.remove(key)
    }

    override fun storeAll(keys: Collection<Key>) {
        mKeys.addAll(keys)
    }

    override fun removeAll(keys: Collection<Key>) {
        mKeys.removeAll(keys.toSet())
    }

    override fun isStored(key: Key): Boolean {
        return mKeys.contains(key)
    }

    override fun getAllStoredKeys(): Collection<Key> {
        return ArrayList<Key>(mKeys)
    }

    override fun getStoredKeysCount(): Int {
        return mKeys.size
    }

    override fun clear() {
        mKeys.clear()
    }
}
