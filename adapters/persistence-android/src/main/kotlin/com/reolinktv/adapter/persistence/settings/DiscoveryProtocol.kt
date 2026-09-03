package com.reolinktv.adapter.persistence.settings

/**
 * The user-selectable discovery protocol. This is a settings concern, not a
 * camera-domain concern — cameras carry their own auth/streams and never know
 * which protocol discovered them.
 */
enum class DiscoveryProtocol { REOLINK, ONVIF }
