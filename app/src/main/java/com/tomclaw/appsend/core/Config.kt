package com.tomclaw.appsend.core

const val PRIMARY_HOST: String = "appteka.store"
const val HOST_URL: String = "https://$PRIMARY_HOST"
// Built-in fallback list (primary first). Add purchased mirror root domains here;
// newer mirrors can also be pushed dynamically via StandByApi (status.php).
val BUILTIN_MIRRORS: List<String> = listOf(PRIMARY_HOST, "appteka.org")
const val STAND_BY_HOST_URL: String = "https://tomclaw.com"
const val BANANALYTICS_URL: String = "https://bnn.citron.dev"
const val BANANALYTICS_API_KEY: String = "bnn_y2zEuodSTELhSoKeh_4ldiLFuJilThQ9"
