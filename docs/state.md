# State

An interface shows values that change. FilaMCUI supports three ways to supply them, and you can mix them freely.

## Getters: values you already have

Most values in a mod already live somewhere: in your config object, in Minecraft's player, in a server list. Pass a getter and the element reads it once per frame:

```java
text(() -> {
    var player = Minecraft.getInstance().player;
    return player == null ? "–" : Math.round(player.getHealth()) + " ♥";
});
```

Controls take a getter and a setter. Your object stays the single source of truth, and changes made anywhere (a command, another screen, a config reload) appear on their own:

```java
static final class Options {
    private boolean autosave = true;
    boolean autosave() { return autosave; }
    void setAutosave(boolean value) { autosave = value; }
}

toggle().bind(options::autosave, options::setAutosave);
```

Reading a getter every frame is cheap for fields and simple calculations. Keep getters free of side effects and of slow work such as I/O.

## State: interface state

`State<T>` is an observable value owned by your code. Elements that show it update when it changes:

```java
State<Integer> count = State.of(0);
return row(
    iconButton(Icons.MINUS).onClick(() -> count.update(value -> value - 1)),
    text(count).role(TextRole.HEADLINE),
    iconButton(Icons.PLUS).onClick(() -> count.update(value -> value + 1))
).gap(8);
```

- `get()`, `set(value)`, `update(function)`.
- Setting a value equal to the current one (by `equals`) does nothing.
- `subscribe(listener)` returns a `Subscription`; call `close()` to stop. Listeners run synchronously inside `set`.
- Changing a state from inside its own listener is rejected, which prevents feedback loops.

Controls bind to it with `bind(state)`.

## Derived values

`map` and `Observable.combine` derive values. They are computed lazily, only while something reads them, and recomputed only when an input changed:

```java
Observable<String> label = Observable.combine(players, capacity, (online, max) -> online + " of " + max + " online");
Observable<Boolean> full = Observable.combine(players, capacity, (online, max) -> online >= max);
return row(text(label), badge("Full").visible(full)).gap(6);
```

```java
static Observable<Integer> total(ListState<Integer> scores) {
    return scores.map(list -> list.stream().mapToInt(Integer::intValue).sum());
}
```

`Observable.constant(value)` wraps a fixed value where an observable is expected.

## Lists

`ListState<T>` is an observable list: `add`, `remove`, `set`, `removeIf`, `clear`, `setAll`. `each(list, key, builder)` keeps one element per item, matched by key, so items that stay keep their elements and state:

```java
column(
    button("Add player").onClick(() -> players.add("Player " + (players.size() + 1))),
    each(players, name -> name, name -> row(avatar(name), text(name).grow(1),
        iconButton(Icons.CLOSE).onClick(() -> players.remove(name))).gap(6))
).gap(6);
```

For long lists use `list(observableList, rowBuilder)`, which is virtualized.

## Reacting to changes

`watch` runs code when a value changes, checked once per frame while the element is attached. It suits updating an element from a value it can't bind directly:

```java
var bar = progress(0f);
return bar.watch(ping, value -> bar.progress(Math.min(1f, value / 300f)));
```

`watch(() -> getter, consumer)` works with plain getters too, which is how the showcase samples frame times. When you need every change rather than the latest value per frame, `element.subscribe(observable, listener)` is called synchronously on each change while the element is attached.

## Asynchronous data

Do slow work off the client thread and hand the result back. `async` shows a spinner until the future completes, then builds the content on the client thread, or shows an error callout if it failed:

```java
CompletableFuture<List<String>> load = CompletableFuture.supplyAsync(() -> List.of("Lantern Valley", "Copper Coast"));
return async(load, names -> list(names, name -> text(name)).height(80));
```

## Threading

Elements and `State` objects belong to the client thread. Never change them from a background thread or a future's callback: return data instead and use `async`, or schedule the change with `Minecraft.getInstance().execute(...)`.

## Cleanup

There is nothing to unregister in normal use:

- Elements that show a value (`text(state)`, `bind(state)`, `bind(getter, setter)`, `watch`, `visible(observable)`) poll it once per frame while attached. They register no listener, so they never keep your objects or states alive.
- Subscriptions opened with `element.subscribe(observable, listener)` close when the element detaches and reopen when it attaches again.
- When a screen closes, its elements detach. Your `State` objects are then referenced only by your own code.

If you call `State.subscribe` yourself, close the returned `Subscription` when you are done.
