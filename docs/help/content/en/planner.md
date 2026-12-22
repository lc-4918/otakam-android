# Planning a route

Otakam draws a route between two places, suited to your activity.

## Planning {#compute}

1. Tap the {{planner_title}} button, at the bottom right of the map.
2. Type the start and then the destination. Choose a place from the list.
3. The route is worked out by itself and appears on the map.

For each field, you can also choose {{planner_current_position}} or {{planner_pick_on_map}}. If location is on, the start is already your position.

![Typing a place](planner-suggestions)

## The route panel {#panel}

1. The activity.
2. {{planner_add_step}}.
3. {{planner_action_save}}: puts the route in the library.
4. {{action_follow_track}}: sets off on the route right away, without saving it.
5. The three dots, for the [other actions](#actions).

Drag the handle to enlarge or reduce the panel. Reduced, it leaves the map free and keeps your route. The {{planner_title}} button opens it again.

![A planned route](planner-route)

## From planning to following {#follow}

1. Plan your route.
2. Tap {{action_follow_track}}.

The panel folds away, the map centers on you and the [dashboard](outing#dashboard) opens on the route. The line takes the look of a followed track, without the start, destination and stop badges. The off-track alert is already on.

![The followed route](planner-follow)

If you are still far from the route, the dashboard gives the distance left to reach it. Following starts by itself within 30 meters.

![Reaching the route](planner-join)

Nothing is added to the library. To keep the route, also tap {{planner_action_save}}. To stop, close the dashboard with its cross.

## Choosing the activity {#discipline}

| Activity | What the route looks for |
| {{profile_road_bike}} | Paved roads. |
| {{profile_hybrid_bike}} | Small roads and smooth ways. |
| {{profile_gravel}} | Tracks and unpaved roads, with some paved road. |
| {{profile_mtb}} | Tracks and paths. |
| {{profile_foot}} | Tracks and hiking paths. |

Changing the activity works out the route again. To always start with the same one, set {{settings_section_default_discipline}} in {{settings_title}}, {{settings_tab_map}} tab, under {{settings_sw_planner}}.

![The activities](planner-discipline)

## Adding and moving stops {#steps}

- {{planner_add_step}} inserts a stop before the destination. A route can have 25 points in total.
- Pressing and holding the map also lets you add that place as a stop.
- Drag the badge of a stop to change the order.
- The bin removes a stop.

The route is worked out again after each change.

## Profile and details {#details}

Below the figures, {{planner_tab_profile}} shows the climbs and the descents. {{planner_tab_details}} shows the surfaces and the way types.

![The surfaces of the route](planner-details)

## Saving, exporting, clearing {#actions}

- {{planner_action_save}} puts the route in the library. You can then follow it, edit it or send it.
- {{planner_action_export}} creates a GPX file.
- {{planner_alert_sound}} turns on or off the sound played when you move away from the route.
- {{planner_reset}} clears the stops and the route.

> To set off right away, there is no need to save: tap [{{action_follow_track}}](#follow).

![The other actions](planner-menu)

## Planning without a network {#offline}

To plan a route without the Internet, download the data for the region before you leave:

1. Open {{settings_title}}, {{settings_tab_map}} tab.
2. Tap the arrow next to {{settings_sw_planner}}.
3. Under {{settings_section_offline_routing}}, tap {{routing_zones_add}}. Tap an area to see its size and download it.

A whole country can take up a gigabyte. Use Wi-Fi. Searching for a place by name also works without a network in the regions you have downloaded, but not searching for an address with its number.

![The regions to download](planner-offline)
