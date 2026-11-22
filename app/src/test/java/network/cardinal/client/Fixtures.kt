package network.cardinal.client

import org.json.JSONArray
import org.json.JSONObject

/*
 * Records by name, as Api gives them from a reply. These tests write them in
 * JSON for brevity; it is how the tests write a record down, never what goes
 * to the service.
 */

fun fixture(json: String): Rec = fixture(JSONObject(json))

fun fixture(o: JSONObject): Rec {
    val out = LinkedHashMap<String, Any>()
    for (k in o.keys()) held(o.get(k))?.let { out[k] = it }
    return Rec(out)
}

private fun held(v: Any?): Any? = when (v) {
    null, JSONObject.NULL -> null
    is JSONObject -> fixture(v)
    is JSONArray -> (0 until v.length()).mapNotNull { held(v.get(it)) }
    is Number -> v.toLong()
    else -> v
}
