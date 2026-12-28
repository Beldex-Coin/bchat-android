package com.beldex.libbchat.messaging.sending_receiving.notifications
enum class Server(val url: String, val publicKey: String) {
    LATEST("http://pushnotificationv2.rpcnode.stream", "d6caced35a04f65022468b2854fbe61aa86f415c4832876353dc774a2848b30c"),
    LEGACY("https://bchatpushnotification.rpcnode.stream", "456fda8fcfb9d8725f64c6bfdbd8016abb5049362697062b6fb575c502a1d065")}