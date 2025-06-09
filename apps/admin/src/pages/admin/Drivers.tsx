import { useState } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";

const Drivers = () => {
  const [drivers, setDrivers] = useState([{ id: 1, name: "Alice" }, { id: 2, name: "Bob" }]);
  const [newDriverName, setNewDriverName] = useState("");

  return (
    <Card className="shadow-md">
      <CardHeader>
        <CardTitle>Manage Drivers</CardTitle>
      </CardHeader>
      <CardContent>
        <div className="mb-4">
          <input
            type="text"
            placeholder="Driver Name"
            className="border p-2 mr-2 rounded"
            value={newDriverName}
            onChange={(e) => setNewDriverName(e.target.value)}
          />
          <Button
            onClick={() => {
              if (newDriverName) {
                setDrivers([...drivers, { id: Date.now(), name: newDriverName }]);
                setNewDriverName("");
              }
            }}
            className="px-4 py-2 border border-chair-secondary bg-white hover:bg-chair-secondary hover:text-white text-chair-secondary rounded transition"
          >
            Add Driver
          </Button>
        </div>
        <table className="w-full border-collapse border border-gray-300">
          <thead>
            <tr>
              <th className="border border-gray-300 px-2 py-1">Name</th>
              <th className="border border-gray-300 px-2 py-1">Action</th>
            </tr>
          </thead>
          <tbody>
            {drivers.map((driver) => (
              <tr key={driver.id}>
                <td className="border border-gray-300 px-2 py-1">{driver.name}</td>
                <td className="border border-gray-300 px-2 py-1 flex justify-center items-center">
                  <Button
                    onClick={() => setDrivers(drivers.filter((d) => d.id !== driver.id))}
                    className="px-5 py-1 bg-white border border-chair-primary text-chair-primary hover:bg-chair-primary hover:text-white rounded transition"
                  >
                    Delete
                  </Button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </CardContent>
    </Card>
  );
};

export default Drivers; 