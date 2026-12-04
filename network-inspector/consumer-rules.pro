# No consumer rules are needed, and whatever is added here also affects the whole host app.
#
# - The plugin injects the hook calls before R8 runs, so R8 already sees them.
# - androidx.startup ships the rule that keeps initializers.
# - OkHttp is optional: keeping a class that references it breaks apps that do not have it
#   (checked by :r8-smoke).
