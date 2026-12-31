/*
 * Copyright (C) 2016 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.aefyr.sai.installerx.util

import java.io.UnsupportedEncodingException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.util.ArrayList
import java.util.HashMap

/**
 * XML pull style parser of Android binary XML resources, such as `AndroidManifest.xml`.
 *
 * For an input document, the parser outputs an event stream (see `EVENT_... constants` via
 * [getEventType] and [next] methods. Additional information about the current
 * event can be obtained via an assortment of getters, for example, [getName] or
 * [getAttributeNameResourceId].
 */
class AndroidBinXmlParser @Throws(XmlParserException::class) constructor(xml: ByteBuffer) {
    private val mXml: ByteBuffer
    private var mStringPool: StringPool? = null
    private var mResourceMap: ResourceMap? = null
    private var mDepth = 0
    private var mCurrentEvent = EVENT_START_DOCUMENT
    private var mCurrentElementName: String? = null
    private var mCurrentElementNamespace: String? = null
    private var mCurrentElementAttributeCount = 0
    private var mCurrentElementAttributes: MutableList<Attribute>? = null
    private var mCurrentElementAttributesContents: ByteBuffer? = null
    private var mCurrentElementAttrSizeBytes = 0

    init {
        xml.order(ByteOrder.LITTLE_ENDIAN)
        var resXmlChunk: Chunk? = null
        while (xml.hasRemaining()) {
            val chunk = Chunk.get(xml)
            if (chunk == null) {
                break
            }
            if (chunk.getType() == Chunk.TYPE_RES_XML) {
                resXmlChunk = chunk
                break
            }
        }
        if (resXmlChunk == null) {
            throw XmlParserException("No XML chunk in file")
        }
        mXml = resXmlChunk.getContents()
    }

    /**
     * Returns the depth of the current element. Outside of the root of the document the depth is
     * `0`. The depth is incremented by `1` before each `start element` event and
     * is decremented by `1` after each `end element` event.
     */
    fun getDepth(): Int {
        return mDepth
    }

    /**
     * Returns the type of the current event. See `EVENT_...` constants.
     */
    fun getEventType(): Int {
        return mCurrentEvent
    }

    /**
     * Returns the local name of the current element or `null` if the current event does not
     * pertain to an element.
     */
    fun getName(): String? {
        if ((mCurrentEvent != EVENT_START_ELEMENT) && (mCurrentEvent != EVENT_END_ELEMENT)) {
            return null
        }
        return mCurrentElementName
    }

    /**
     * Returns the namespace of the current element or `null` if the current event does not
     * pertain to an element. Returns an empty string if the element is not associated with a
     * namespace.
     */
    fun getNamespace(): String? {
        if ((mCurrentEvent != EVENT_START_ELEMENT) && (mCurrentEvent != EVENT_END_ELEMENT)) {
            return null
        }
        return mCurrentElementNamespace
    }

    /**
     * Returns the number of attributes of the element associated with the current event or
     * `-1` if no element is associated with the current event.
     */
    fun getAttributeCount(): Int {
        if (mCurrentEvent != EVENT_START_ELEMENT) {
            return -1
        }
        return mCurrentElementAttributeCount
    }

    /**
     * Returns the resource ID corresponding to the name of the specified attribute of the current
     * element or `0` if the name is not associated with a resource ID.
     *
     * @throws IndexOutOfBoundsException if the index is out of range or the current event is not a
     * `start element` event
     * @throws XmlParserException if a parsing error is occurred
     */
    @Throws(XmlParserException::class)
    fun getAttributeNameResourceId(index: Int): Int {
        return getAttribute(index).getNameResourceId()
    }

    /**
     * Returns the name of the specified attribute of the current element.
     *
     * @throws IndexOutOfBoundsException if the index is out of range or the current event is not a
     * `start element` event
     * @throws XmlParserException if a parsing error is occurred
     */
    @Throws(XmlParserException::class)
    fun getAttributeName(index: Int): String {
        return getAttribute(index).getName()
    }

    /**
     * Returns the name of the specified attribute of the current element or an empty string if
     * the attribute is not associated with a namespace.
     *
     * @throws IndexOutOfBoundsException if the index is out of range or the current event is not a
     * `start element` event
     * @throws XmlParserException if a parsing error is occurred
     */
    @Throws(XmlParserException::class)
    fun getAttributeNamespace(index: Int): String {
        return getAttribute(index).getNamespace()
    }

    /**
     * Returns the value type of the specified attribute of the current element. See
     * `VALUE_TYPE_...` constants.
     *
     * @throws IndexOutOfBoundsException if the index is out of range or the current event is not a
     * `start element` event
     * @throws XmlParserException if a parsing error is occurred
     */
    @Throws(XmlParserException::class)
    fun getAttributeValueType(index: Int): Int {
        val type = getAttribute(index).getValueType()
        return when (type) {
            Attribute.TYPE_STRING -> VALUE_TYPE_STRING
            Attribute.TYPE_INT_DEC, Attribute.TYPE_INT_HEX -> VALUE_TYPE_INT
            Attribute.TYPE_REFERENCE -> VALUE_TYPE_REFERENCE
            Attribute.TYPE_INT_BOOLEAN -> VALUE_TYPE_BOOLEAN
            Attribute.TYPE_FLOAT -> VALUE_TYPE_FLOAT
            else -> VALUE_TYPE_UNSUPPORTED
        }
    }

    /**
     * Returns the integer value of the specified attribute of the current element. See
     * `VALUE_TYPE_...` constants.
     *
     * @throws IndexOutOfBoundsException if the index is out of range or the current event is not a
     * `start element` event.
     * @throws XmlParserException if a parsing error is occurred
     */
    @Throws(XmlParserException::class)
    fun getAttributeIntValue(index: Int): Int {
        return getAttribute(index).getIntValue()
    }

    /**
     * Returns the boolean value of the specified attribute of the current element. See
     * `VALUE_TYPE_...` constants.
     *
     * @throws IndexOutOfBoundsException if the index is out of range or the current event is not a
     * `start element` event.
     * @throws XmlParserException if a parsing error is occurred
     */
    @Throws(XmlParserException::class)
    fun getAttributeBooleanValue(index: Int): Boolean {
        return getAttribute(index).getBooleanValue()
    }

    /**
     * Returns the float value of the specified attribute of the current element. See
     * `VALUE_TYPE_...` constants.
     *
     * @throws IndexOutOfBoundsException if the index is out of range or the current event is not a
     * `start element` event.
     * @throws XmlParserException if a parsing error is occurred
     */
    @Throws(XmlParserException::class)
    fun getAttributeFloatValue(index: Int): Float {
        return getAttribute(index).getFloatValue()
    }

    /**
     * Returns the string value of the specified attribute of the current element. See
     * `VALUE_TYPE_...` constants.
     *
     * @throws IndexOutOfBoundsException if the index is out of range or the current event is not a
     * `start element` event.
     * @throws XmlParserException if a parsing error is occurred
     */
    @Throws(XmlParserException::class)
    fun getAttributeStringValue(index: Int): String {
        return getAttribute(index).getStringValue()
    }

    private fun getAttribute(index: Int): Attribute {
        if (mCurrentEvent != EVENT_START_ELEMENT) {
            throw IndexOutOfBoundsException("Current event not a START_ELEMENT")
        }
        if (index < 0) {
            throw IndexOutOfBoundsException("index must be >= 0")
        }
        if (index >= mCurrentElementAttributeCount) {
            throw IndexOutOfBoundsException(
                    "index must be <= attr count (" + mCurrentElementAttributeCount + ")")
        }
        parseCurrentElementAttributesIfNotParsed()
        return mCurrentElementAttributes!!.get(index)
    }

    /**
     * Advances to the next parsing event and returns its type. See `EVENT_...` constants.
     */
    @Throws(XmlParserException::class)
    fun next(): Int {
        // Decrement depth if the previous event was "end element".
        if (mCurrentEvent == EVENT_END_ELEMENT) {
            mDepth--
        }
        // Read events from document, ignoring events that we don't report to caller. Stop at the
        // earliest event which we report to caller.
        while (mXml.hasRemaining()) {
            val chunk = Chunk.get(mXml)
            if (chunk == null) {
                break
            }
            when (chunk.getType()) {
                Chunk.TYPE_STRING_POOL -> {
                    if (mStringPool != null) {
                        throw XmlParserException("Multiple string pools not supported")
                    }
                    mStringPool = StringPool(chunk)
                }
                Chunk.RES_XML_TYPE_START_ELEMENT -> {
                    val stringPool = mStringPool
                    if (stringPool == null) {
                        throw XmlParserException(
                                "Named element encountered before string pool")
                    }
                    val contents = chunk.getContents()
                    if (contents.remaining() < 20) {
                        throw XmlParserException(
                                "Start element chunk too short. Need at least 20 bytes. Available: "
                                        + contents.remaining() + " bytes")
                    }
                    val nsId = getUnsignedInt32(contents)
                    val nameId = getUnsignedInt32(contents)
                    val attrStartOffset = getUnsignedInt16(contents)
                    val attrSizeBytes = getUnsignedInt16(contents)
                    val attrCount = getUnsignedInt16(contents)
                    val attrEndOffset = attrStartOffset + attrCount.toLong() * attrSizeBytes
                    contents.position(0)
                    if (attrStartOffset > contents.remaining()) {
                        throw XmlParserException(
                                "Attributes start offset out of bounds: " + attrStartOffset
                                        + ", max: " + contents.remaining())
                    }
                    if (attrEndOffset > contents.remaining().toLong()) {
                        throw XmlParserException(
                                "Attributes end offset out of bounds: " + attrEndOffset
                                        + ", max: " + contents.remaining())
                    }
                    mCurrentElementName = stringPool.getString(nameId)
                    mCurrentElementNamespace =
                            if (nsId == NO_NAMESPACE) "" else stringPool.getString(nsId)
                    mCurrentElementAttributeCount = attrCount
                    mCurrentElementAttributes = null
                    mCurrentElementAttrSizeBytes = attrSizeBytes
                    mCurrentElementAttributesContents =
                            sliceFromTo(contents, attrStartOffset.toLong(), attrEndOffset)
                    mDepth++
                    mCurrentEvent = EVENT_START_ELEMENT
                    return mCurrentEvent
                }
                Chunk.RES_XML_TYPE_END_ELEMENT -> {
                    val stringPool = mStringPool
                    if (stringPool == null) {
                        throw XmlParserException(
                                "Named element encountered before string pool")
                    }
                    val contents = chunk.getContents()
                    if (contents.remaining() < 8) {
                        throw XmlParserException(
                                "End element chunk too short. Need at least 8 bytes. Available: "
                                        + contents.remaining() + " bytes")
                    }
                    val nsId = getUnsignedInt32(contents)
                    val nameId = getUnsignedInt32(contents)
                    mCurrentElementName = stringPool.getString(nameId)
                    mCurrentElementNamespace =
                            if (nsId == NO_NAMESPACE) "" else stringPool.getString(nsId)
                    mCurrentEvent = EVENT_END_ELEMENT
                    mCurrentElementAttributes = null
                    mCurrentElementAttributesContents = null
                    return mCurrentEvent
                }
                Chunk.RES_XML_TYPE_RESOURCE_MAP -> {
                    if (mResourceMap != null) {
                        throw XmlParserException("Multiple resource maps not supported")
                    }
                    mResourceMap = ResourceMap(chunk)
                }
                else -> {
                    // Unknown chunk type -- ignore
                }
            }
        }
        mCurrentEvent = EVENT_END_DOCUMENT
        return mCurrentEvent
    }

    private fun parseCurrentElementAttributesIfNotParsed() {
        if (mCurrentElementAttributes != null) {
            return
        }
        val attributes = ArrayList<Attribute>(mCurrentElementAttributeCount)
        mCurrentElementAttributes = attributes
        for (i in 0 until mCurrentElementAttributeCount) {
            val startPosition = i * mCurrentElementAttrSizeBytes
            val attr =
                    sliceFromTo(
                            mCurrentElementAttributesContents!!,
                            startPosition,
                            startPosition + mCurrentElementAttrSizeBytes)
            val nsId = getUnsignedInt32(attr)
            val nameId = getUnsignedInt32(attr)
            attr.position(attr.position() + 7) // skip ignored fields
            val valueType = getUnsignedInt8(attr)
            val valueData = getUnsignedInt32(attr)
            attributes.add(
                    Attribute(
                            nsId,
                            nameId,
                            valueType,
                            valueData.toInt(),
                            mStringPool!!,
                            mResourceMap))
        }
    }

    private class Attribute(
            private val mNsId: Long,
            private val mNameId: Long,
            private val mValueType: Int,
            private val mValueData: Int,
            private val mStringPool: StringPool,
            private val mResourceMap: ResourceMap?) {
        fun getNameResourceId(): Int {
            return mResourceMap?.getResourceId(mNameId) ?: 0
        }

        @Throws(XmlParserException::class)
        fun getName(): String {
            return mStringPool.getString(mNameId)
        }

        @Throws(XmlParserException::class)
        fun getNamespace(): String {
            return if (mNsId != NO_NAMESPACE) mStringPool.getString(mNsId) else ""
        }

        fun getValueType(): Int {
            return mValueType
        }

        @Throws(XmlParserException::class)
        fun getIntValue(): Int {
            return when (mValueType) {
                TYPE_REFERENCE, TYPE_INT_DEC, TYPE_INT_HEX, TYPE_INT_BOOLEAN -> mValueData
                else -> throw XmlParserException("Cannot coerce to int: value type " + mValueType)
            }
        }

        @Throws(XmlParserException::class)
        fun getFloatValue(): Float {
            return when (mValueType) {
                TYPE_FLOAT -> Float.fromBits(mValueData)
                else -> throw XmlParserException("Cannot coerce to float: value type " + mValueType)
            }
        }

        @Throws(XmlParserException::class)
        fun getBooleanValue(): Boolean {
            return when (mValueType) {
                TYPE_INT_BOOLEAN -> mValueData != 0
                else -> throw XmlParserException(
                        "Cannot coerce to boolean: value type " + mValueType)
            }
        }

        @Throws(XmlParserException::class)
        fun getStringValue(): String {
            return when (mValueType) {
                TYPE_STRING -> mStringPool.getString(mValueData.toLong() and 0xffffffffL)
                TYPE_INT_DEC -> Integer.toString(mValueData)
                TYPE_INT_HEX -> "0x" + Integer.toHexString(mValueData)
                TYPE_INT_BOOLEAN -> (mValueData != 0).toString()
                TYPE_REFERENCE -> "@" + Integer.toHexString(mValueData)
                TYPE_FLOAT -> Float.fromBits(mValueData).toString()
                else -> throw XmlParserException(
                        "Cannot coerce to string: value type " + mValueType)
            }
        }

        companion object {
            const val TYPE_REFERENCE = 1
            const val TYPE_STRING = 3
            const val TYPE_FLOAT = 0x4
            const val TYPE_INT_DEC = 0x10
            const val TYPE_INT_HEX = 0x11
            const val TYPE_INT_BOOLEAN = 0x12
        }
    }

    /**
     * Chunk of a document. Each chunk is tagged with a type and consists of a header followed by
     * contents.
     */
    private class Chunk(
            private val mType: Int,
            private val mHeader: ByteBuffer,
            private val mContents: ByteBuffer) {
        fun getContents(): ByteBuffer {
            val result = mContents.slice()
            result.order(mContents.order())
            return result
        }

        fun getHeader(): ByteBuffer {
            val result = mHeader.slice()
            result.order(mHeader.order())
            return result
        }

        fun getType(): Int {
            return mType
        }

        companion object {
            const val TYPE_STRING_POOL = 1
            const val TYPE_RES_XML = 3
            const val RES_XML_TYPE_START_ELEMENT = 0x0102
            const val RES_XML_TYPE_END_ELEMENT = 0x0103
            const val RES_XML_TYPE_RESOURCE_MAP = 0x0180
            const val HEADER_MIN_SIZE_BYTES = 8

            /**
             * Consumes the chunk located at the current position of the input and returns the chunk
             * or `null` if there is no chunk left in the input.
             *
             * @throws XmlParserException if the chunk is malformed
             */
            @JvmStatic
            @Throws(XmlParserException::class)
            fun get(input: ByteBuffer): Chunk? {
                if (input.remaining() < HEADER_MIN_SIZE_BYTES) {
                    // Android ignores the last chunk if its header is too big to fit into the file
                    input.position(input.limit())
                    return null
                }
                val originalPosition = input.position()
                val type = getUnsignedInt16(input)
                val headerSize = getUnsignedInt16(input)
                val chunkSize = getUnsignedInt32(input)
                val chunkRemaining = chunkSize - 8
                if (chunkRemaining > input.remaining().toLong()) {
                    // Android ignores the last chunk if it's too big to fit into the file
                    input.position(input.limit())
                    return null
                }
                if (headerSize < HEADER_MIN_SIZE_BYTES) {
                    throw XmlParserException(
                            "Malformed chunk: header too short: " + headerSize + " bytes")
                } else if (headerSize.toLong() > chunkSize) {
                    throw XmlParserException(
                            "Malformed chunk: header too long: " + headerSize + " bytes. Chunk size: "
                                    + chunkSize + " bytes")
                }
                val contentStartPosition = originalPosition + headerSize
                val chunkEndPosition = originalPosition + chunkSize
                val chunk =
                        Chunk(
                                type,
                                sliceFromTo(input, originalPosition, contentStartPosition),
                                sliceFromTo(input, contentStartPosition.toLong(), chunkEndPosition))
                input.position(chunkEndPosition.toInt())
                return chunk
            }
        }
    }

    /**
     * String pool of a document. Strings are referenced by their `0`-based index in the pool.
     */
    private class StringPool @Throws(XmlParserException::class) constructor(chunk: Chunk) {
        private val mChunkContents: ByteBuffer
        private val mStringsSection: ByteBuffer
        private val mStringCount: Int
        private val mUtf8Encoded: Boolean
        private val mCachedStrings: MutableMap<Int, String> = HashMap()

        /**
         * Constructs a new string pool from the provided chunk.
         *
         * @throws XmlParserException if a parsing error occurred
         */
        init {
            val header = chunk.getHeader()
            val headerSizeBytes = header.remaining()
            header.position(Chunk.HEADER_MIN_SIZE_BYTES)
            if (header.remaining() < 20) {
                throw XmlParserException(
                        "XML chunk's header too short. Required at least 20 bytes. Available: "
                                + header.remaining() + " bytes")
            }
            val stringCount = getUnsignedInt32(header)
            if (stringCount > Int.MAX_VALUE.toLong()) {
                throw XmlParserException("Too many strings: " + stringCount)
            }
            mStringCount = stringCount.toInt()
            val styleCount = getUnsignedInt32(header)
            if (styleCount > Int.MAX_VALUE.toLong()) {
                throw XmlParserException("Too many styles: " + styleCount)
            }
            val flags = getUnsignedInt32(header)
            val stringsStartOffset = getUnsignedInt32(header)
            val stylesStartOffset = getUnsignedInt32(header)
            val contents = chunk.getContents()
            if (mStringCount > 0) {
                val stringsSectionStartOffsetInContents =
                        (stringsStartOffset - headerSizeBytes).toInt()
                val stringsSectionEndOffsetInContents =
                        if (styleCount > 0) {
                            // Styles section follows the strings section
                            if (stylesStartOffset < stringsStartOffset) {
                                throw XmlParserException(
                                        "Styles offset (" + stylesStartOffset + ") < strings offset ("
                                                + stringsStartOffset + ")")
                            }
                            (stylesStartOffset - headerSizeBytes).toInt()
                        } else {
                            contents.remaining()
                        }
                mStringsSection =
                        sliceFromTo(
                                contents,
                                stringsSectionStartOffsetInContents,
                                stringsSectionEndOffsetInContents)
            } else {
                mStringsSection = ByteBuffer.allocate(0)
            }
            mUtf8Encoded = (flags and FLAG_UTF8.toLong()) != 0L
            mChunkContents = contents
        }

        /**
         * Returns the string located at the specified `0`-based index in this pool.
         *
         * @throws XmlParserException if the string does not exist or cannot be decoded
         */
        @Throws(XmlParserException::class)
        fun getString(index: Long): String {
            if (index < 0) {
                throw XmlParserException("Unsuported string index: " + index)
            } else if (index >= mStringCount.toLong()) {
                throw XmlParserException(
                        "Unsuported string index: " + index + ", max: " + (mStringCount - 1))
            }
            val idx = index.toInt()
            val cached = mCachedStrings.get(idx)
            if (cached != null) {
                return cached
            }
            val offsetInStringsSection = getUnsignedInt32(mChunkContents, idx * 4)
            if (offsetInStringsSection >= mStringsSection.capacity().toLong()) {
                throw XmlParserException(
                        "Offset of string idx " + idx + " out of bounds: " + offsetInStringsSection
                                + ", max: " + (mStringsSection.capacity() - 1))
            }
            mStringsSection.position(offsetInStringsSection.toInt())
            val result =
                    if (mUtf8Encoded)
                        getLengthPrefixedUtf8EncodedString(mStringsSection)
                    else
                        getLengthPrefixedUtf16EncodedString(mStringsSection)
            mCachedStrings.put(idx, result)
            return result
        }

        companion object {
            private const val FLAG_UTF8 = 1 shl 8

            @Throws(XmlParserException::class)
            private fun getLengthPrefixedUtf16EncodedString(encoded: ByteBuffer): String {
                // If the length (in uint16s) is 0x7fff or lower, it is stored as a single uint16.
                // Otherwise, it is stored as a big-endian uint32 with highest bit set. Thus, the range
                // of supported values is 0 to 0x7fffffff inclusive.
                var lengthChars = getUnsignedInt16(encoded)
                if ((lengthChars and 0x8000) != 0) {
                    lengthChars = ((lengthChars and 0x7fff) shl 16) or getUnsignedInt16(encoded)
                }
                if (lengthChars > Int.MAX_VALUE / 2) {
                    throw XmlParserException("String too long: " + lengthChars + " uint16s")
                }
                val lengthBytes = lengthChars * 2
                val arr: ByteArray
                val arrOffset: Int
                if (encoded.hasArray()) {
                    arr = encoded.array()
                    arrOffset = encoded.arrayOffset() + encoded.position()
                    encoded.position(encoded.position() + lengthBytes)
                } else {
                    arr = ByteArray(lengthBytes)
                    arrOffset = 0
                    encoded.get(arr)
                }
                // Reproduce the behavior of Android runtime which requires that the UTF-16 encoded
                // array of bytes is NULL terminated.
                if ((arr[arrOffset + lengthBytes] != 0.toByte())
                        || (arr[arrOffset + lengthBytes + 1] != 0.toByte())) {
                    throw XmlParserException("UTF-16 encoded form of string not NULL terminated")
                }
                try {
                    return String(arr, arrOffset, lengthBytes, Charset.forName("UTF-16LE"))
                } catch (e: UnsupportedEncodingException) {
                    throw RuntimeException("UTF-16LE character encoding not supported", e)
                }
            }

            @Throws(XmlParserException::class)
            private fun getLengthPrefixedUtf8EncodedString(encoded: ByteBuffer): String {
                // If the length (in bytes) is 0x7f or lower, it is stored as a single uint8. Otherwise,
                // it is stored as a big-endian uint16 with highest bit set. Thus, the range of
                // supported values is 0 to 0x7fff inclusive.
                // Skip UTF-16 encoded length (in uint16s)
                var lengthBytes = getUnsignedInt8(encoded)
                if ((lengthBytes and 0x80) != 0) {
                    lengthBytes = ((lengthBytes and 0x7f) shl 8) or getUnsignedInt8(encoded)
                }
                // Read UTF-8 encoded length (in bytes)
                lengthBytes = getUnsignedInt8(encoded)
                if ((lengthBytes and 0x80) != 0) {
                    lengthBytes = ((lengthBytes and 0x7f) shl 8) or getUnsignedInt8(encoded)
                }
                val arr: ByteArray
                val arrOffset: Int
                if (encoded.hasArray()) {
                    arr = encoded.array()
                    arrOffset = encoded.arrayOffset() + encoded.position()
                    encoded.position(encoded.position() + lengthBytes)
                } else {
                    arr = ByteArray(lengthBytes)
                    arrOffset = 0
                    encoded.get(arr)
                }
                // Reproduce the behavior of Android runtime which requires that the UTF-8 encoded array
                // of bytes is NULL terminated.
                if (arr[arrOffset + lengthBytes] != 0.toByte()) {
                    throw XmlParserException("UTF-8 encoded form of string not NULL terminated")
                }
                try {
                    return String(arr, arrOffset, lengthBytes, Charset.forName("UTF-8"))
                } catch (e: UnsupportedEncodingException) {
                    throw RuntimeException("UTF-8 character encoding not supported", e)
                }
            }
        }
    }

    /**
     * Resource map of a document. Resource IDs are referenced by their `0`-based index in the
     * map.
     */
    private class ResourceMap @Throws(XmlParserException::class) constructor(chunk: Chunk) {
        private val mChunkContents: ByteBuffer
        private val mEntryCount: Int

        /**
         * Constructs a new resource map from the provided chunk.
         *
         * @throws XmlParserException if a parsing error occurred
         */
        init {
            mChunkContents = chunk.getContents().slice()
            mChunkContents.order(chunk.getContents().order())
            // Each entry of the map is four bytes long, containing the int32 resource ID.
            mEntryCount = mChunkContents.remaining() / 4
        }

        /**
         * Returns the resource ID located at the specified `0`-based index in this pool or
         * `0` if the index is out of range.
         */
        fun getResourceId(index: Long): Int {
            if ((index < 0) || (index >= mEntryCount.toLong())) {
                return 0
            }
            val idx = index.toInt()
            // Each entry of the map is four bytes long, containing the int32 resource ID.
            return mChunkContents.getInt(idx * 4)
        }
    }

    /**
     * Indicates that an error occurred while parsing a document.
     */
    class XmlParserException : Exception {
        private companion object {
            private const val serialVersionUID = 1L
        }

        constructor(message: String) : super(message)

        constructor(message: String, cause: Throwable?) : super(message, cause)
    }

    companion object {
        /**
         * Event: start of document.
         */
        const val EVENT_START_DOCUMENT = 1

        /**
         * Event: end of document.
         */
        const val EVENT_END_DOCUMENT = 2

        /**
         * Event: start of an element.
         */
        const val EVENT_START_ELEMENT = 3

        /**
         * Event: end of an document.
         */
        const val EVENT_END_ELEMENT = 4

        /**
         * Attribute value type is not supported by this parser.
         */
        const val VALUE_TYPE_UNSUPPORTED = 0

        /**
         * Attribute value is a string. Use [getAttributeStringValue] to obtain it.
         */
        const val VALUE_TYPE_STRING = 1

        /**
         * Attribute value is an integer. Use [getAttributeIntValue] to obtain it.
         */
        const val VALUE_TYPE_INT = 2

        /**
         * Attribute value is a resource reference. Use [getAttributeIntValue] to obtain it.
         */
        const val VALUE_TYPE_REFERENCE = 3

        /**
         * Attribute value is a boolean. Use [getAttributeBooleanValue] to obtain it.
         */
        const val VALUE_TYPE_BOOLEAN = 4

        /**
         * Attribute value is a float. Use [getAttributeFloatValue] to obtain it.
         */
        const val VALUE_TYPE_FLOAT = 5

        private const val NO_NAMESPACE = 0xffffffffL

        /**
         * Returns new byte buffer whose content is a shared subsequence of this buffer's content
         * between the specified start (inclusive) and end (exclusive) positions. As opposed to
         * [ByteBuffer.slice], the returned buffer's byte order is the same as the source
         * buffer's byte order.
         */
        private fun sliceFromTo(source: ByteBuffer, start: Long, end: Long): ByteBuffer {
            if (start < 0) {
                throw IllegalArgumentException("start: " + start)
            }
            if (end < start) {
                throw IllegalArgumentException("end < start: " + end + " < " + start)
            }
            val capacity = source.capacity()
            if (end > capacity.toLong()) {
                throw IllegalArgumentException("end > capacity: " + end + " > " + capacity)
            }
            return sliceFromTo(source, start.toInt(), end.toInt())
        }

        /**
         * Returns new byte buffer whose content is a shared subsequence of this buffer's content
         * between the specified start (inclusive) and end (exclusive) positions. As opposed to
         * [ByteBuffer.slice], the returned buffer's byte order is the same as the source
         * buffer's byte order.
         */
        private fun sliceFromTo(source: ByteBuffer, start: Int, end: Int): ByteBuffer {
            if (start < 0) {
                throw IllegalArgumentException("start: " + start)
            }
            if (end < start) {
                throw IllegalArgumentException("end < start: " + end + " < " + start)
            }
            val capacity = source.capacity()
            if (end > source.capacity()) {
                throw IllegalArgumentException("end > capacity: " + end + " > " + capacity)
            }
            val originalLimit = source.limit()
            val originalPosition = source.position()
            try {
                source.position(0)
                source.limit(end)
                source.position(start)
                val result = source.slice()
                result.order(source.order())
                return result
            } finally {
                source.position(0)
                source.limit(originalLimit)
                source.position(originalPosition)
            }
        }

        private fun getUnsignedInt8(buffer: ByteBuffer): Int {
            return buffer.get().toInt() and 0xff
        }

        private fun getUnsignedInt16(buffer: ByteBuffer): Int {
            return buffer.getShort().toInt() and 0xffff
        }

        private fun getUnsignedInt32(buffer: ByteBuffer): Long {
            return buffer.getInt().toLong() and 0xffffffffL
        }

        private fun getUnsignedInt32(buffer: ByteBuffer, position: Int): Long {
            return buffer.getInt(position).toLong() and 0xffffffffL
        }
    }
}
