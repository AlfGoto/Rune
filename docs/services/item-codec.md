# Items as text

- **You need to:** store ItemStacks as text (player storage, saves).
- **Use:** `ItemStackCodec.encode / decode` (`storage`, Base64 of Paper item bytes).
- **Never:** Your own serializer.
