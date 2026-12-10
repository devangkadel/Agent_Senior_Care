# Conversation Memory

## Purpose

Conversation memory allows the AI to remember important information across multiple interactions, making conversations feel more natural and personalised.

---

# Why Memory Is Needed

Without memory:

User:
"I have two daughters."

Later:

"What are my daughters doing?"

The assistant has no context.

With memory:

The assistant remembers the earlier conversation and can respond more naturally.

---

# Types of Memory

## Short-Term Memory

Stores the current conversation.

Example:

User:
Hello

Assistant:
Hello! How are you today?

User:
I feel lonely.

The assistant remembers the previous messages within the same conversation.

---

## Long-Term Memory

Stores information across conversations.

Examples:

* User likes gardening.
* User enjoys reading books.
* User has two grandchildren.
* User's favourite hobby is painting.
* User prefers morning walks.

This information will be stored and reused in future conversations.

---

# Initial Implementation (Phase 1)

For the first version of the application:

* No database
* No vector database
* No embeddings

Conversation memory will be maintained in memory using Java collections.

Example:

Map<String, List<Conversation>>

where:

* Key = userId
* Value = conversation history

---

# Future Implementation

Later phases will introduce:

* H2 Database
* SQLite
* PostgreSQL
* Vector database for semantic memory
* Conversation summarisation
* Memory retrieval based on relevance

---

# Memory Lifecycle

User sends message

↓

Retrieve conversation history

↓

Append current message

↓

Send context to the LLM

↓

Receive response

↓

Store assistant response

↓

Save updated conversation

---

# Long-Term Goal

The AI should remember meaningful information rather than every message.

Examples of information worth remembering:

* Family members
* Hobbies
* Daily routines
* Favourite activities
* Birthdays
* Preferred communication style

Examples that should generally not be stored as long-term memory:

* Temporary greetings
* One-off questions
* Session-specific information with no future value

This selective memory approach keeps conversations relevant while avoiding unnecessary storage.
