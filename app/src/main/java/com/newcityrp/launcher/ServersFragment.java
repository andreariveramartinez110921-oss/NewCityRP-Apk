package com.newcityrp.launcher;

import android.os.AsyncTask;
import android.os.Bundle;
import android.content.Context;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.content.SharedPreferences;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.joom.paranoid.Obfuscate;
import com.squareup.picasso.Picasso;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Obfuscate
public class ServersFragment extends Fragment {

    private ServerListRepository serverListRepository;
    private AlertManager alertManager;
    private FavoriteManager favoriteManager;
    private RecyclerView recyclerView;
    private MaterialButton btnFavorite, btnHosted, addNewServerButton;
    private TextView textServersTitle;
    private final List<AsyncTask<?, ?, ?>> runningTasks = new ArrayList<>();

    // Track current tab state
    private boolean isFavoriteMode = false;
    private boolean isFavLiveDataFeched = false;
    private boolean isHostedLiveDataFeched = false;

    // Server lists
    private List<Server> hostedServerList = new ArrayList<>();
    private List<Server> favoriteServerList = new ArrayList<>();
    private ServerAdapter currentAdapter;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        serverListRepository = new ServerListRepository(requireContext());
        alertManager = new AlertManager(requireActivity());
        favoriteManager = new FavoriteManager(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_servers, container, false);

        initializeViews(view);
        setupTabSwitching();
        setupRecyclerView();

        // Start with favorite mode
        switchToFavoriteMode();

        return view;
    }

    private void initializeViews(View view) {
        recyclerView = view.findViewById(R.id.recyclerViewServers);
        btnFavorite = view.findViewById(R.id.btnFavorite);
        btnHosted = view.findViewById(R.id.btnHosted);
        addNewServerButton = view.findViewById(R.id.addNewServerButton);
        textServersTitle = view.findViewById(R.id.textServersTitle);

        addNewServerButton.setOnClickListener(v -> showAddServerDialog());
    }

    private void setupTabSwitching() {
        btnFavorite.setOnClickListener(v -> switchToFavoriteMode());
        btnHosted.setOnClickListener(v -> switchToHostedMode());
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
    }

    private void switchToFavoriteMode() {
        if(isFavoriteMode) return;
        isFavoriteMode = true;
        updateTabButtonStyles();
        textServersTitle.setText("Add Custom Server");
        addNewServerButton.setVisibility(View.VISIBLE);
        loadFavoriteServers();
    }

    private void switchToHostedMode() {
        if(!isFavoriteMode) return;
        isFavoriteMode = false;
        updateTabButtonStyles();
        textServersTitle.setText("Available Servers");
        addNewServerButton.setVisibility(View.GONE);
        loadHostedServers();
    }

    private void updateTabButtonStyles() {
        if (isFavoriteMode) {
            // Active favorite button
            btnFavorite.setBackgroundTintList(getResources().getColorStateList(R.color.colorPrimaryAccent));
            btnFavorite.setTextColor(getResources().getColor(android.R.color.white));
            btnFavorite.setStrokeWidth(0);

            // Inactive hosted button
            btnHosted.setBackgroundTintList(getResources().getColorStateList(android.R.color.transparent));
            btnHosted.setTextColor(getResources().getColor(android.R.color.darker_gray));
            btnHosted.setStrokeWidth(2);
        } else {
            // Active hosted button
            btnHosted.setBackgroundTintList(getResources().getColorStateList(R.color.colorPrimaryAccent));
            btnHosted.setTextColor(getResources().getColor(android.R.color.white));
            btnHosted.setStrokeWidth(0);

            // Inactive favorite button
            btnFavorite.setBackgroundTintList(getResources().getColorStateList(android.R.color.transparent));
            btnFavorite.setTextColor(getResources().getColor(android.R.color.darker_gray));
            btnFavorite.setStrokeWidth(2);
        }
    }

    private void loadFavoriteServers() {
        if(!isFavLiveDataFeched) favoriteServerList = favoriteManager.getFavoriteServersAsObjects();
        currentAdapter = new ServerAdapter(favoriteServerList, getContext(), true);
        recyclerView.setAdapter(currentAdapter);

        if(isFavLiveDataFeched) return;
        isFavLiveDataFeched = true;
        // Refresh server data asynchronously
        Context appContext = getContext() != null ? getContext().getApplicationContext() : null;
        for (Server server : favoriteServerList) {
            FetchServerDetailsTask task = new FetchServerDetailsTask(server, currentAdapter, appContext, true);
            runningTasks.add(task);
            task.execute();
        }
    }

    private void loadHostedServers() {
        if(isHostedLiveDataFeched)
        {
            currentAdapter = new ServerAdapter(hostedServerList, getContext(), false);
            recyclerView.setAdapter(currentAdapter);
            return;
        }
        serverListRepository.fetchServerList(new ServerListRepository.DataCallback() {
            @Override
            public void onSuccess(JSONObject data) {
                parseAndDisplayHostedServers(data);
            }

            @Override
            public void onFailure(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    alertManager.showAlert("Failed to load servers list.", AlertManager.AlertType.ERROR);
                });
            }
        });
    }

    private void parseAndDisplayHostedServers(JSONObject jsonResponse) {
        try {
            JSONArray filesArray = jsonResponse.getJSONArray("query");
            hostedServerList.clear();

            for (int i = 0; i < filesArray.length(); i++) {
                JSONObject fileObject = filesArray.getJSONObject(i);

                String serverName = fileObject.getString("name");
                String serverIp = fileObject.getString("ip");
                int serverPort = fileObject.getInt("port");
                boolean serverPassword = fileObject.getBoolean("password");
                int onlinePlayers = fileObject.getInt("online");
                int maxPlayers = fileObject.getInt("maxplayers");
                String logo = fileObject.optString("logo", "");

                Server server = new Server(serverName, serverIp, serverPort, serverPassword, onlinePlayers, maxPlayers);
                server.setLogoUrl(logo); // Add this method to Server class
                hostedServerList.add(server);
            }

            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                currentAdapter = new ServerAdapter(hostedServerList, getContext(), false);
                recyclerView.setAdapter(currentAdapter);

                if(isHostedLiveDataFeched) return;
                isHostedLiveDataFeched = true;
                // Refresh server data asynchronously
                Context appContext = getContext() != null ? getContext().getApplicationContext() : null;
                for (Server server : hostedServerList) {
                    FetchServerDetailsTask task = new FetchServerDetailsTask(server, currentAdapter, appContext, false);
                    runningTasks.add(task);
                    task.execute();
                }
            });

        } catch (JSONException e) {
            e.printStackTrace();
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() ->
                    alertManager.showAlert("Failed to parse servers list.", AlertManager.AlertType.ERROR));
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isFavoriteMode) {
            loadFavoriteServers();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Cancel all running tasks
        for (AsyncTask<?, ?, ?> task : runningTasks) {
            if (task != null && task.getStatus() != AsyncTask.Status.FINISHED) {
                task.cancel(true);
            }
        }
        runningTasks.clear();
    }

    public class ServerAdapter extends RecyclerView.Adapter<ServerAdapter.ServerViewHolder> {
        private final List<Server> serverList;
        private final Context context;
        private final boolean isFavoriteAdapter;

        public ServerAdapter(List<Server> serverList, Context context, boolean isFavoriteAdapter) {
            this.serverList = serverList;
            this.context = context;
            this.isFavoriteAdapter = isFavoriteAdapter;
        }

        @NonNull
        @Override
        public ServerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_server, parent, false);
            return new ServerViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ServerViewHolder holder, int position) {
            Server server = serverList.get(position);

            // Set server name
            holder.tvServerName.setText(server.getName().strip());

            // Set player count
            holder.tvPlayerCount.setText(server.getOnlinePlayers() + " / " + server.getMaxPlayers());

            // Set ping (you'll need to calculate this in FetchServerDetailsTask)
            String pingText = (server.getPing() >= 0) ? server.getPing() + " ms" : "0 ms";
            holder.tvPing.setText(pingText);

            // Set lock status
            holder.imgLockStatus.setImageResource(server.hasPassword() ?
                    R.drawable.ic_lock_red : R.drawable.ic_lock_open_green);

            // Set online status
            setOnlineStatus(holder, server);

            // Load server logo
            loadServerLogo(holder.imgServerLogo, server.getLogoUrl());

            // Show/hide favorite heart
            if (isFavoriteAdapter) {
                holder.imgFavoriteHeart.setVisibility(View.VISIBLE);
                holder.imgFavoriteHeart.setImageResource(R.drawable.ic_heart_red);
            } else {
                holder.imgFavoriteHeart.setVisibility(favoriteManager.isServerFavorite(server) ? View.VISIBLE : View.GONE);
                if (holder.imgFavoriteHeart.getVisibility() == View.VISIBLE) {
                    holder.imgFavoriteHeart.setImageResource(R.drawable.ic_heart_red);
                }
            }

            // Set click listeners
            holder.itemView.setOnClickListener(v -> showServerDetailsDialog(server));
            holder.btnJoinServer.setOnClickListener(v -> quickJoinServer(server));

            // Animation
            holder.itemView.setTranslationY(20f);
            holder.itemView.setAlpha(0f);
            holder.itemView.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setDuration(200)
                    .setStartDelay(20L * (position % 10))
                    .start();
        }

        private void setOnlineStatus(ServerViewHolder holder, Server server) {
            if (server.getPing() <= 0) {
                holder.tvOnlineStatus.setText("Offline");
                holder.tvOnlineStatus.setTextColor(context.getResources().getColor(android.R.color.holo_red_light));
                holder.tvOnlineStatus.setBackgroundResource(R.drawable.status_offline_bg);
            } else if (server.getOnlinePlayers() >= server.getMaxPlayers()) {
                holder.tvOnlineStatus.setText("Full");
                holder.tvOnlineStatus.setTextColor(context.getResources().getColor(android.R.color.holo_orange_light));
                holder.tvOnlineStatus.setBackgroundResource(R.drawable.status_full_bg);
            } else {
                holder.tvOnlineStatus.setText("Online");
                holder.tvOnlineStatus.setTextColor(context.getResources().getColor(android.R.color.holo_green_light));
                holder.tvOnlineStatus.setBackgroundResource(R.drawable.status_online_bg);
            }
        }

        private void loadServerLogo(ImageView imageView, String logoUrl) {
            if (logoUrl != null && !logoUrl.isEmpty()) {
                Picasso.get()
                        .load(logoUrl)
                        .placeholder(R.drawable.samp)
                        .error(R.drawable.samp)
                        .into(imageView);
            } else {
                imageView.setImageResource(R.drawable.samp);
            }
        }

        @Override
        public int getItemCount() {
            return serverList.size();
        }

        public void updateServer(Server updatedServer) {
            int index = serverList.indexOf(updatedServer);
            if (index >= 0) {
                serverList.set(index, updatedServer);
                notifyItemChanged(index);
            }
        }

        class ServerViewHolder extends RecyclerView.ViewHolder {
            TextView tvServerName, tvPlayerCount, tvPing, tvOnlineStatus;
            ImageView imgLockStatus, imgServerLogo, imgFavoriteHeart;
            MaterialButton btnJoinServer;

            public ServerViewHolder(View itemView) {
                super(itemView);
                tvServerName = itemView.findViewById(R.id.tvServerName);
                tvPlayerCount = itemView.findViewById(R.id.tvPlayerCount);
                tvPing = itemView.findViewById(R.id.tvPing);
                tvOnlineStatus = itemView.findViewById(R.id.tvOnlineStatus);
                imgLockStatus = itemView.findViewById(R.id.imgLockStatus);
                imgServerLogo = itemView.findViewById(R.id.imgServerLogo);
                imgFavoriteHeart = itemView.findViewById(R.id.imgFavoriteHeart);
                btnJoinServer = itemView.findViewById(R.id.btnJoinServer);
            }
        }
    }

    private void quickJoinServer(Server server) {
        SharedPreferences updatepref = requireActivity().getSharedPreferences("GameUpdatePrefs", Context.MODE_PRIVATE);
        SharedPreferences sharedPreferences = requireActivity().getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
        String status = updatepref.getString("update_status", "checking");
        String playerNickname = sharedPreferences.getString("nickname", "");

        if(!status.equals("ready_to_play")) {
            alertManager.showAlert("You must update game data to play!", AlertManager.AlertType.ERROR);
        } else if(playerNickname.length() < 3) {
            alertManager.showAlert("Please set your nickname in settings!", AlertManager.AlertType.ERROR);
        } else if(server.hasPassword()) {
            // Show password dialog for quick join
            showServerDetailsDialog(server);
        } else {
            alertManager.showAlert("Joining server " + server.getName(), AlertManager.AlertType.INFO);
            ServerJoinHelper joinHelper = new ServerJoinHelper(requireContext());
            joinHelper.joinServer(server, playerNickname, "");
        }
    }

    public void showServerDetailsDialog(Server server) {
        Boolean FavStatus = favoriteManager.isServerFavorite(server);
        CustomDialog Cdialog = new CustomDialog(requireContext());
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_server_details, null);

        TextView tvServerNameDetail = dialogView.findViewById(R.id.tvServerNameDetail);
        TextView tvServerIPPortDetail = dialogView.findViewById(R.id.tvServerIPPortDetail);
        TextView tvPlayerCountDetail = dialogView.findViewById(R.id.tvPlayerCountDetail);
        ImageView imgJoinServer = dialogView.findViewById(R.id.imgJoinServer);
        ImageView imgFavoriteServer = dialogView.findViewById(R.id.imgFavoriteServer);
        EditText nicknameField = dialogView.findViewById(R.id.nicknameField);
        EditText passwordField = dialogView.findViewById(R.id.passwordField);

        SharedPreferences sharedPreferences = requireActivity().getSharedPreferences("AppSettings", Context.MODE_PRIVATE);
        String playerNickname = sharedPreferences.getString("nickname", "");
        nicknameField.setText(playerNickname);

        if(!server.hasPassword()) {
            passwordField.setVisibility(View.GONE);
        }

        tvServerNameDetail.setText("Server Name: " + server.getName());
        tvServerIPPortDetail.setText("Server Ip: " + server.getIp() + ":" + server.getPort());
        tvPlayerCountDetail.setText("Players: " + server.getOnlinePlayers() + "/" + server.getMaxPlayers());

        // Set favorite icon
        if (favoriteManager.isServerFavorite(server)) {
            imgFavoriteServer.setImageResource(R.drawable.ic_heart_red);
        } else {
            imgFavoriteServer.setImageResource(R.drawable.ic_heart_white);
        }

        AlertDialog dialog = Cdialog.showCustomDialog(dialogView);

        imgFavoriteServer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if(favoriteManager.isServerFavorite(server)) {
                    imgFavoriteServer.setImageResource(R.drawable.ic_heart_white);
                    favoriteManager.removeServerFromFavorites(server);
                } else {
                    imgFavoriteServer.setImageResource(R.drawable.ic_heart_red);
                    favoriteManager.addServerToFavorites(server);
                }
            }
        });

        imgJoinServer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SharedPreferences updatepref = requireActivity().getSharedPreferences("GameUpdatePrefs", Context.MODE_PRIVATE);
                String status = updatepref.getString("update_status", "checking");
                String NickName = nicknameField.getText().toString().trim();
                String ServerPass = passwordField.getText().toString().trim();
                if(!status.equals("ready_to_play")) {
                    alertManager.showAlert("You must update game data to play!", AlertManager.AlertType.ERROR);
                } else if(NickName.length() < 3) {
                    alertManager.showAlert("You must enter a nickname!", AlertManager.AlertType.ERROR);
                } else if(server.hasPassword() && ServerPass.length() < 1) {
                    alertManager.showAlert("You must enter the server password!", AlertManager.AlertType.ERROR);
                } else {
                    alertManager.showAlert("Joining server "+server.getName(), AlertManager.AlertType.INFO);
                    ServerJoinHelper joinHelper = new ServerJoinHelper(requireContext());
                    joinHelper.joinServer(server, NickName, ServerPass);
                    dialog.dismiss();
                }
            }
        });

        dialog.setOnDismissListener(d -> {
            if(favoriteManager.isServerFavorite(server) != FavStatus) isFavLiveDataFeched = false;
            if (isFavoriteMode) {
                if(favoriteManager.isServerFavorite(server) != FavStatus) loadFavoriteServers();  // Reloads list from manager, removing unfavorited servers
            } else if (currentAdapter != null) {
                int position = hostedServerList.indexOf(server);
                if (position != -1 && currentAdapter != null) {
                    currentAdapter.notifyItemChanged(position);
                }
            }
        });
    }

    private void showAddServerDialog() {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_server, null);

        EditText ipInput = dialogView.findViewById(R.id.ipInput);
        MaterialButton btnAdd = dialogView.findViewById(R.id.btnAdd);
        MaterialButton btnCancel = dialogView.findViewById(R.id.btnCancel);

        CustomDialog customDialog = new CustomDialog(requireContext());
        AlertDialog dialog = customDialog.showCustomDialog(dialogView);

        btnAdd.setOnClickListener(v -> {
            String ipAddress = ipInput.getText().toString().trim();

            // Validate IP and port input
            if (isValidIpPort(ipAddress)) {
                String[] parts = ipAddress.split(":");
                String ip = parts[0];
                int port = (parts.length > 1) ? Integer.parseInt(parts[1]) : 7777; // Default port 7777 if missing

                addServerToFavorites(ip, port);
                dialog.cancel();
            } else {
                alertManager.showAlert("Invalid IP or port format!", AlertManager.AlertType.ERROR);
            }
        });

        btnCancel.setOnClickListener(v -> dialog.cancel());
    }

    // Validate IP and port based on regex patterns
    private boolean isValidIpPort(String valueOf) {
        // Regex to match IP or domain with optional port
        Pattern compile = Pattern.compile("^(((?!-)[A-Za-z0-9-]{1,63}(?<!-)\\.)+[A-Za-z]{2,6}|localhost|(([0-9]{1,3}\\.){3})[0-9]{1,3}):[0-9]{1,5}$");
        // Regex to match IP or domain without port
        Pattern compile2 = Pattern.compile("^(((?!-)[A-Za-z0-9-]{1,63}(?<!-)\\.)+[A-Za-z]{2,6}|localhost|(([0-9]{1,3}\\.){3})[0-9]{1,3})$");

        // Check if the input matches either regex
        if (compile.matcher(valueOf).matches() || compile2.matcher(valueOf).matches()) {
            int i = 7777;
            String str = ":";
            if (valueOf.contains(str)) {
                String[] split = valueOf.split(str);
                String str2 = split[0];
                i = Integer.parseInt(split[1]);  // Parse port if provided
                valueOf = str2;  // Update the valueOf with the IP
            }
            return true;  // Valid input
        }
        return false;  // Invalid input
    }

    // Add the server to favorites
    private void addServerToFavorites(String ipAddress, int port) {
        Server server = new Server("loading", ipAddress, port, false, 0, 100);
        // Assuming FavoriteManager handles adding servers to a list or database
        if (!favoriteManager.isServerFavorite(server)) {
            favoriteManager.addServerToFavorites(server);
            alertManager.showAlert("Server added to favorites!", AlertManager.AlertType.SUCCESS);

            isFavLiveDataFeched = false;
            loadFavoriteServers();
        } else {
            alertManager.showAlert("Server already in favorites!", AlertManager.AlertType.ERROR);
        }
    }

    // Updated FetchServerDetailsTask to handle ping calculation
    private class FetchServerDetailsTask extends AsyncTask<Void, Void, ServerQueryResult> {
        private final Server server;
        private final ServerAdapter adapter;
        private final Context appContext;
        private final boolean isFavorite;

        public FetchServerDetailsTask(Server server, ServerAdapter adapter, Context appContext, boolean isFavorite) {
            this.server = server;
            this.adapter = adapter;
            this.appContext = appContext;
            this.isFavorite = isFavorite;
        }

        @Override
        protected ServerQueryResult doInBackground(Void... voids) {
            if (isCancelled()) return null;
            if (appContext == null) return null;

            long startTime = System.currentTimeMillis();
            ServerQuery serverQuery = new ServerQuery(server.getIp(), server.getPort(), appContext);
            String[] serverInfo = null;

            try {
                if (serverQuery.pingServer()) {
                    serverInfo = serverQuery.getServerInfo();
                }
            } finally {
                serverQuery.closeSocket();
            }

            long pingTime = System.currentTimeMillis() - startTime;
            return new ServerQueryResult(serverInfo, (int) pingTime);
        }

        @Override
        protected void onPostExecute(ServerQueryResult result) {
            if (isCancelled()) return;
            if (!isAdded()) return;

            // Check if any data changed before updating
            boolean shouldUpdate = false;

            if (result != null && result.serverInfo != null) {
                String[] serverInfo = result.serverInfo;

                String newName = serverInfo[3];
                boolean hasPassword = Boolean.parseBoolean(serverInfo[0]);
                int newOnlinePlayers = 0;
                int newMaxPlayers = 0;

                try {
                    newOnlinePlayers = Integer.parseInt(serverInfo[1]);
                    newMaxPlayers = Integer.parseInt(serverInfo[2]);
                } catch (NumberFormatException e) {
                    e.printStackTrace();
                }

                if (!server.getName().equals(newName) || server.getName().equals("loading")) {
                    server.setName(newName);
                    shouldUpdate = true;
                }

                if (server.getOnlinePlayers() != newOnlinePlayers) {
                    server.setOnlinePlayers(newOnlinePlayers);
                    shouldUpdate = true;
                }

                if (server.getMaxPlayers() != newMaxPlayers) {
                    server.setMaxPlayers(newMaxPlayers);
                    shouldUpdate = true;
                }

                if (server.hasPassword() != hasPassword) {
                    server.setHasPassword(hasPassword);
                    shouldUpdate = true;
                }

                // Update ping
                server.setPing(result.pingTime);
                shouldUpdate = true;
            }
            else {
                // Add this: Handle failure
                server.setPing(-1);  // Sentinel for "unknown"
                shouldUpdate = true;
            }
            if (shouldUpdate) {
                if (isFavorite) {
                    favoriteManager.updateFavoriteServerDetails(server);
                }
                adapter.updateServer(server);
            }
        }
    }

    // Helper class for server query results
    private static class ServerQueryResult {
        final String[] serverInfo;
        final int pingTime;

        ServerQueryResult(String[] serverInfo, int pingTime) {
            this.serverInfo = serverInfo;
            this.pingTime = pingTime;
        }
    }
}