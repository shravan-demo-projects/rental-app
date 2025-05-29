import { useState } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";

const Pincodes = () => {
  const [pincodeList, setPincodeList] = useState([{ id: 1, code: "500001" }]);
  const [newPincode, setNewPincode] = useState("");

  return (
    <Card className="shadow-md">
      <CardHeader>
        <CardTitle>Manage Delivery Pincodes</CardTitle>
      </CardHeader>
      <CardContent>
        <div className="mb-4">
          <input
            type="text"
            placeholder="New Pincode"
            className="border p-2 mr-2 rounded"
            value={newPincode}
            onChange={(e) => setNewPincode(e.target.value)}
          />
          <Button
            onClick={() => {
              if (newPincode) {
                setPincodeList([...pincodeList, { id: Date.now(), code: newPincode }]);
                setNewPincode("");
              }
            }}
            className="px-4 py-2 border border-chair-secondary bg-white hover:bg-chair-secondary hover:text-white text-chair-secondary rounded transition"
          >
            Add Pincode
          </Button>
        </div>
        <table className="w-full border-collapse border border-gray-300">
          <thead>
            <tr>
              <th className="border border-gray-300 px-2 py-1">Pincode</th>
              <th className="border border-gray-300 px-2 py-1">Action</th>
            </tr>
          </thead>
          <tbody>
            {pincodeList.map((item) => (
              <tr key={item.id}>
                <td className="border border-gray-300 px-2 py-1">{item.code}</td>
                <td className="border border-gray-300 px-2 py-1 flex justify-center items-center">
                  <Button
                    onClick={() => setPincodeList(pincodeList.filter((p) => p.id !== item.id))}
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

export default Pincodes; 